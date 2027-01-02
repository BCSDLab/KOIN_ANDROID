# Feature Setting Module - AGENTS.md

`feature/setting` is a Compose-first Orbit module for the app settings screen and the language selection screen.

## Keep In Mind

- Use the existing Compose + Orbit patterns for screens and ViewModels.
- Keep setting-specific flows inside this module.
- Hand-offs to `koin` Activities (profile edit, change password, notification, terms, open source license, developer setting) are passed in as callbacks from `koin/ui/setting/SettingActivity`.
- Reuse shared onboarding, analytics, and design-system components before adding module-local alternatives.
- Keep Setting-specific UI state in the feature layer; ViewModels still call use cases rather than repositories directly.

## Focus Areas

- Settings main screen (account, notification, language, service terms, app version, contact)
- Language selection screen (the selected language is saved through `SetAppLanguageUseCase`; applying it app-wide is a separate task)

## Read First

- Root `AGENTS.md`
- `core/AGENTS.md`
- `core/navigation/AGENTS.md`
- `core/designsystem/AGENTS.md`
- `core/onboarding/AGENTS.md`
