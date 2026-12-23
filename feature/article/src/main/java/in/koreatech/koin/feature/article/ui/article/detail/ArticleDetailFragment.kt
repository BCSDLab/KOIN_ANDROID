package `in`.koreatech.koin.feature.article.ui.article.detail

import android.app.DownloadManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import dagger.hilt.android.AndroidEntryPoint
import `in`.koreatech.koin.core.activity.WebViewActivity
import `in`.koreatech.koin.core.analytics.BoardAnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventCategory
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.dialog.ImageZoomableDialog
import `in`.koreatech.koin.core.download.FileDownloadManager
import `in`.koreatech.koin.core.toast.ToastUtil
import `in`.koreatech.koin.core.webview.loadKoreatechHtml
import `in`.koreatech.koin.core.webview.setOnImageClickListener
import `in`.koreatech.koin.domain.util.DateFormatUtil
import `in`.koreatech.koin.domain.util.TimeUtil
import `in`.koreatech.koin.feature.article.R
import `in`.koreatech.koin.feature.article.databinding.FragmentArticleDetailBinding
import `in`.koreatech.koin.feature.article.enums.LinkType
import `in`.koreatech.koin.feature.article.model.AiSummaryStatus
import `in`.koreatech.koin.feature.article.model.ArticleAiSummaryState
import `in`.koreatech.koin.feature.article.model.ArticleHeaderState
import `in`.koreatech.koin.feature.article.model.ArticleState
import `in`.koreatech.koin.feature.article.model.AttachmentState
import `in`.koreatech.koin.feature.article.model.toSummaryString
import `in`.koreatech.koin.feature.article.ui.article.adapter.AttachmentAdapter
import `in`.koreatech.koin.feature.article.ui.article.adapter.HotArticleAdapter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import org.jsoup.Jsoup

@AndroidEntryPoint
class ArticleDetailFragment : Fragment() {
    @Inject
    lateinit var articleDetailViewModelFactory: ArticleDetailViewModel.Factory
    private val navController by lazy { findNavController() }

    private var _binding: FragmentArticleDetailBinding? = null
    private val binding get() = _binding!!

    private val attachmentAdapter = AttachmentAdapter(::onAttachmentClick, ::onAttachmentLongClick)
    private val hotArticleAdapter = HotArticleAdapter(::onHotArticleClick)

    private val attachmentDownloadManager: FileDownloadManager by lazy {
        FileDownloadManager(viewLifecycleOwner, requireContext()).apply {
            setOnDownloadSuccessListener {
                ToastUtil.getInstance().makeShort(getString(R.string.download_complete))
            }
        }
    }

    private val viewModel: ArticleDetailViewModel by viewModels {
        ArticleDetailViewModel.provideFactory(
            articleDetailViewModelFactory,
            requireArguments().getInt(ARTICLE_ID),
            requireArguments().getInt(NAVIGATED_BOARD_ID)
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentArticleDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.htmlView.setOnPreDrawListener { viewModel.setIsLoading(true) }
        binding.htmlView.setOnPostDrawListener { viewModel.setIsLoading(false) }
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        initArticle()
        initSummary()
        initAttachmentAdapter()
        initHotArticles()
        initButtonClickListeners()
    }

    private fun initArticle() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.article.collectLatest {
                    setHeader(it)
                    setContent(it)
                    initPortalLinkButton(it)

                    if (it.attachments.isEmpty()) {
                        binding.groupAttachment.visibility = View.GONE
                    } else {
                        binding.groupAttachment.visibility = View.VISIBLE
                        attachmentAdapter.submitList(it.attachments)
                    }
                }
            }
        }
    }

    private fun initSummary() {
        val context = requireContext()
        val baseUrl = getString(R.string.koreatech_url)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.article
                    .filter { it.header.id != 0 }
                    .map { it.content }
                    .distinctUntilChanged()
                    .collectLatest { html ->
                        setAiSummary(null)
                        val document = Jsoup.parse(html, baseUrl)
                        val body = document.selectFirst(".bc-s-post-ctnt-area") ?: document.body()
                        val imageList = body.select("img[src]").map { it.absUrl("src") }

                        val imagePaths = runInterruptible(Dispatchers.IO) {
                            val glide = Glide.with(context)
                            imageList.mapNotNull { url ->
                                val target = glide.downloadOnly()
                                    .load(url)
                                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                                    .submit()
                                try {
                                    target.get().absolutePath
                                } catch (_: ExecutionException) {
                                    null
                                } finally {
                                    glide.clear(target)
                                }
                            }
                        }

                        viewModel.aiSummary(body.text(), imagePaths).collect(::setAiSummary)
                    }
            }
        }
    }

    private fun initAttachmentAdapter() {
        binding.recyclerViewAttachments.adapter = attachmentAdapter
        binding.recyclerViewAttachments.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val offset = 25
                    val count = state.itemCount

                    val position = parent.getChildAdapterPosition(view)
                    if (position != count - 1) {
                        outRect.bottom = offset
                    }
                }
            }
        )
    }

    private fun initHotArticles() {
        binding.recyclerViewHotArticles.adapter = hotArticleAdapter
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.hotArticles.collect {
                    hotArticleAdapter.submitList(it)
                }
            }
        }
    }

    private fun initButtonClickListeners() {
        binding.buttonToList.setOnClickListener {
            EventLogger.logCustomEvent(
                BoardAnalyticsConstant.EVENT_NAME,
                EventCategory.CLICK.value,
                BoardAnalyticsConstant.Label.NOTICE_DETAIL_LIST_RETURN,
                BoardAnalyticsConstant.Value.LIST_RETURN
            )
            if (!navController.popBackStack(R.id.articleListFragment, false)) {
                navController.navigate(
                    R.id.articleListFragment,
                    null,
                    navOptions {
                        popUpTo(R.id.nav_graph_article) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                )
            }
        }
    }

    private fun setHeader(article: ArticleState) {
        binding.articleHeader.apply {
            textViewArticleBoardName.text = getString(article.header.board.koreanName)
            textViewArticleTitle.text = article.header.title
            textViewArticleAuthor.text = article.header.author
            try {
                textViewArticleDate.text =
                    TextUtils.concat(
                        DateFormatUtil.getSimpleMonthAndDay(article.header.registeredAt),
                        " ",
                        DateFormatUtil.getDayOfWeek(TimeUtil.stringToDateYYYYMMDD(article.header.registeredAt))
                    )
            } catch (_: Exception) {
            }
            textViewArticleViewCount.text = article.header.viewCount.toString()
        }
    }

    private fun setAiSummary(summary: ArticleAiSummaryState?) {
        val aiSummaryBinding = binding.articleAiSummary
        if (summary == null) {
            aiSummaryBinding.root.visibility = View.GONE
            binding.dividerAiSummaryContent.visibility = View.GONE
            return
        }
        aiSummaryBinding.root.visibility = View.VISIBLE
        binding.dividerAiSummaryContent.visibility = View.VISIBLE
        when (summary.status) {
            AiSummaryStatus.SUCCESS -> {
                aiSummaryBinding.textViewArticleSummaryDescription.visibility = View.VISIBLE
                aiSummaryBinding.textViewArticleSummaryStatus.visibility = View.GONE
                aiSummaryBinding.textViewArticleSummaryDescription.text =
                    summary.summaryItems.toSummaryString()
            }

            AiSummaryStatus.PENDING -> {
                aiSummaryBinding.textViewArticleSummaryDescription.visibility = View.GONE
                aiSummaryBinding.textViewArticleSummaryStatus.visibility = View.VISIBLE
                aiSummaryBinding.textViewArticleSummaryStatus.text =
                    getString(R.string.article_ai_summary_pending)
            }

            AiSummaryStatus.UNAVAILABLE -> {
                aiSummaryBinding.textViewArticleSummaryDescription.visibility = View.GONE
                aiSummaryBinding.textViewArticleSummaryStatus.visibility = View.VISIBLE
                aiSummaryBinding.textViewArticleSummaryStatus.text =
                    getString(R.string.article_ai_summary_unavailable)
            }

            AiSummaryStatus.NOT_SUPPORTED -> {
                aiSummaryBinding.textViewArticleSummaryDescription.visibility = View.GONE
                aiSummaryBinding.textViewArticleSummaryStatus.visibility = View.VISIBLE
                aiSummaryBinding.textViewArticleSummaryStatus.text =
                    getString(R.string.article_ai_summary_unsupported)
            }
        }
    }

    private fun setContent(article: ArticleState) {
        // binding.htmlView.setHtml(article.content)
        binding.webView.apply {
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    val url = request.url.toString()
                    val mimeType = when {
                        url.endsWith(".png", true) -> "image/png"
                        url.endsWith(".webp", true) -> "image/webp"
                        url.endsWith(".jpg", true) || url.endsWith(".jpeg", true) -> "image/jpeg"
                        else -> return super.shouldInterceptRequest(view, request)
                    }

                    val compressFormat = when {
                        url.endsWith(".png", true) -> Bitmap.CompressFormat.PNG
                        url.endsWith(".webp", true) -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
                        url.endsWith(".jpg", true) || url.endsWith(".jpeg", true) -> Bitmap.CompressFormat.JPEG
                        else -> return super.shouldInterceptRequest(view, request)
                    }

                    val bitmap = try {
                        Glide.with(view.context)
                            .asBitmap()
                            .load(url)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .submit()
                            .get()
                    } catch (_: Exception) {
                        return super.shouldInterceptRequest(view, request)
                    }

                    return WebResourceResponse(mimeType, "UTF-8", bitmap.getBitmapInputStream(compressFormat))
                }
            }
            setOnImageClickListener(requireActivity()) {
                val dialog =
                    ImageZoomableDialog(requireActivity(), it).apply {
                        initialScale = 0.94f
                        cancelableOnTouchOutside = false
                    }
                dialog.show()
            }
        }.loadKoreatechHtml(requireContext(), article.content)
    }

    private fun Bitmap.getBitmapInputStream(compressFormat: Bitmap.CompressFormat): InputStream {
        val byteArrayOutputStream = ByteArrayOutputStream()
        compress(compressFormat, 80, byteArrayOutputStream)
        val bitmapData: ByteArray = byteArrayOutputStream.toByteArray()
        return ByteArrayInputStream(bitmapData)
    }

    private fun initPortalLinkButton(article: ArticleState) {
        var url = requireContext().getString(R.string.koreatech_url)
        when (article.header.board.linkType) {
            LinkType.NONE -> {
                binding.buttonToPortal.visibility = View.GONE
                return
            }
            LinkType.ARTICLE -> {
                url = article.url
                binding.buttonToPortal.visibility = View.VISIBLE
                binding.buttonToPortal.text = getString(R.string.link_to_original_article)
            }

            LinkType.PORTAL -> {
                binding.buttonToPortal.visibility = View.VISIBLE
                binding.buttonToPortal.text = getString(R.string.link_to_portal)
            }

            LinkType.STEMS -> {
                url = requireContext().getString(R.string.koreatech_stems_url)
                binding.buttonToPortal.visibility = View.VISIBLE
                binding.buttonToPortal.text = getString(R.string.link_to_stems)
            }
        }
        binding.buttonToPortal.setOnClickListener {
            EventLogger.logCustomEvent(
                BoardAnalyticsConstant.EVENT_NAME,
                EventCategory.CLICK.value,
                BoardAnalyticsConstant.Label.NOTICE_DETAIL_ORIGINAL_ENTRY,
                binding.buttonToPortal.text.toString()
            )
            Intent(requireContext(), WebViewActivity::class.java).apply {
                putExtra("url", url)
            }.run(::startActivity)
        }
    }

    private fun onAttachmentClick(attachment: AttachmentState) {
        ToastUtil.getInstance().makeShort(getString(R.string.start_download))
        attachmentDownloadManager.download(
            DownloadManager.Request(Uri.parse(attachment.url))
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, attachment.name)
                .setTitle(attachment.name)
                .setDescription(getString(R.string.downloading))
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
        )
    }

    private fun onAttachmentLongClick(attachment: AttachmentState) {
        ToastUtil.getInstance().makeShort(attachment.name)
    }

    private fun onHotArticleClick(article: ArticleHeaderState) {
        EventLogger.logCustomEvent(
            BoardAnalyticsConstant.EVENT_NAME,
            EventCategory.CLICK.value,
            BoardAnalyticsConstant.Label.NOTICE_DETAIL_POPULAR_POST_ENTRY,
            article.id.toString()
        )
        navController.navigate(
            R.id.action_articleDetailFragment_to_articleDetailFragment,
            Bundle().apply {
                putInt(ARTICLE_ID, article.id)
                putInt(NAVIGATED_BOARD_ID, article.board.id)
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARTICLE_ID = "article_id"
        const val NAVIGATED_BOARD_ID = "navigated_board_id"
    }
}
