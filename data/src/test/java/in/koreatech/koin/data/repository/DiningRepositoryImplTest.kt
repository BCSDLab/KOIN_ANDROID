package `in`.koreatech.koin.data.repository

import `in`.koreatech.koin.data.api.DiningApi
import `in`.koreatech.koin.data.api.auth.DiningAuthApi
import `in`.koreatech.koin.data.dao.DiningDao
import `in`.koreatech.koin.data.entity.DiningEntity
import `in`.koreatech.koin.data.request.dining.DiningSoldOutReportRequest
import `in`.koreatech.koin.data.response.DiningResponse
import `in`.koreatech.koin.data.source.local.DiningLocalDataSource
import `in`.koreatech.koin.data.source.remote.DiningRemoteDataSource
import java.io.IOException
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DiningRepositoryImplTest {

    private class FakeDiningApi(var response: () -> List<DiningResponse>) : DiningApi {
        override suspend fun getDining(date: String): List<DiningResponse> = response()
    }

    private object NoAuthApi : DiningAuthApi {
        override suspend fun postDiningSoldOutReport(diningId: Int, request: DiningSoldOutReportRequest) = Unit
    }

    /** Room처럼 쓰기마다 해당 날짜의 현재 목록을 다시 방출한다. */
    private class FakeDiningDao(initial: List<DiningEntity>) : DiningDao {
        val rows = MutableStateFlow(initial)
        override fun observeDining(cacheDate: String): Flow<List<DiningEntity>> =
            rows.map { all -> all.filter { it.cacheDate == cacheDate } }

        override suspend fun insertDining(dining: List<DiningEntity>) {
            rows.value = rows.value + dining
        }

        override suspend fun deleteDining(cacheDate: String) {
            rows.value = rows.value.filterNot { it.cacheDate == cacheDate }
        }
    }

    private fun entity(date: String) = DiningEntity(
        id = 1, cacheDate = date, date = date, type = "LUNCH", place = "A코너",
        priceCard = "", priceCash = "", kcal = "", menu = listOf("밥"), imageUrl = "",
        createdAt = "", updatedAt = "", soldOutAt = "", changedAt = ""
    )

    private fun repository(api: FakeDiningApi, dao: FakeDiningDao) = DiningRepositoryImpl(
        DiningRemoteDataSource(api, NoAuthApi),
        DiningLocalDataSource(dao)
    )

    @Test
    fun `캐시가 없고 갱신이 실패하면 빈 목록 대신 실패한다`() = runTest {
        val repository = repository(FakeDiningApi { throw IOException("offline") }, FakeDiningDao(emptyList()))

        val result = runCatching { repository.getDining(DATE).first() }

        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun `갱신 실패 뒤 다른 갱신이 빈 식단을 저장하면 실패 대신 빈 목록을 방출한다`() = runTest {
        val api = FakeDiningApi { throw IOException("offline") }
        val dao = FakeDiningDao(listOf(entity(DATE)))
        val repository = repository(api, dao)

        val emissions = mutableListOf<Int>()
        val collector = launch { repository.getDining(DATE).take(2).toList().mapTo(emissions) { it.size } }
        testScheduler.advanceUntilIdle()

        api.response = { emptyList() }
        assertTrue(repository.fetchDining(DATE).isSuccess)
        collector.join()

        assertEquals(listOf(1, 0), emissions)
    }

    private companion object {
        const val DATE = "261204"
    }
}
