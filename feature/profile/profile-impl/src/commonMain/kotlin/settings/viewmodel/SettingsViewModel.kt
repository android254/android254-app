package ke.kotlinke.android254.feature.profile.impl.settings.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.account.AccountRepository
import ke.kotlinke.android254.core.domain.legal.LegalLinksReader
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.theme.ThemeRepository
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.platform.appversion.AppVersionReader
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.profile.impl.toProfileUpdate
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val memberRepository: MemberRepository,
    private val chapterRepository: ChapterRepository,
    private val themeRepository: ThemeRepository,
    private val accountRepository: AccountRepository,
    appVersionReader: AppVersionReader,
    legalLinksReader: LegalLinksReader,
) : Android254ViewModel<SettingsUiState, SettingsEvent, SettingsEffect>(
        SettingsUiState(
            versionName = appVersionReader.readVersionName().getOrNull(),
            privacyPolicyUrl = legalLinksReader.readLegalLinks().getOrNull()?.privacyPolicyUrl,
        ),
    ) {
    private var loadJob: Job? = null
    private var member: Member? = null

    init {
        viewModelScope.launch {
            themeRepository.theme.collect { theme -> setState { copy(theme = theme) } }
        }
        load()
    }

    override fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SheetOpened -> setState { copy(sheet = event.sheet) }
            SettingsEvent.SheetClosed -> closeSheet()
            is SettingsEvent.NetworkPicked -> pickNetwork(event.showInNetwork)
            is SettingsEvent.ThemePicked -> pickTheme(event.theme)
            is SettingsEvent.ChapterPicked -> pickChapter(event.chapter)
            SettingsEvent.PrivacyPolicyClicked -> openPrivacyPolicy()
            SettingsEvent.DeleteClicked -> setState { copy(confirmDelete = !deleting) }
            SettingsEvent.DeleteConfirmed -> deleteAccount()
            SettingsEvent.DeleteDismissed -> setState { copy(confirmDelete = false) }
            SettingsEvent.RetryClicked -> load()
        }
    }

    private fun load() {
        loadJob?.cancel()
        setState { copy(loading = profile == null, failed = false) }
        loadJob =
            viewModelScope.launch {
                launch {
                    memberRepository.observeMe().collect { result ->
                        result
                            .onSuccess(::showMember)
                            .onFailure { error ->
                                setState { copy(loading = false, failed = profile == null, offline = error == DomainError.Network) }
                            }
                    }
                }
                launch {
                    chapterRepository.observeHomeChapter().collect { result ->
                        result.onSuccess { chapter -> setState { copy(homeChapter = chapter.toSettingsChapter()) } }
                    }
                }
                launch {
                    chapterRepository.observeChapters().collect { chapters ->
                        val cities = chapters.filter { it.kind == ChapterKind.City }.map { it.toSettingsChapter() }
                        setState { copy(chapters = cities) }
                    }
                }
            }
    }

    private fun showMember(me: Member) {
        member = me
        setState {
            copy(
                loading = false,
                failed = false,
                profile = SettingsProfile(githubHandle = me.githubHandle, showInNetwork = me.showInNetwork),
            )
        }
    }

    private fun closeSheet() {
        setState { copy(sheet = null) }
    }

    private fun pickNetwork(showInNetwork: Boolean) {
        closeSheet()
        val me = member
        if (me == null || me.showInNetwork == showInNetwork || state.value.savingNetwork) {
            return
        }
        setState { copy(savingNetwork = true) }
        viewModelScope.launch {
            memberRepository
                .updateProfile(me.toProfileUpdate().copy(showInNetwork = showInNetwork))
                .onSuccess(::showMember)
                .onFailure { showFailure(it, SettingsMessage.NetworkFailed) }
            setState { copy(savingNetwork = false) }
        }
    }

    private fun pickTheme(theme: ThemeDomain) {
        closeSheet()
        viewModelScope.launch {
            themeRepository
                .setTheme(theme)
                .onFailure { sendEffect(SettingsEffect.ShowMessage(SettingsMessage.ThemeFailed)) }
        }
    }

    private fun pickChapter(chapter: SettingsChapter) {
        closeSheet()
        if (chapter.id == state.value.homeChapter?.id || state.value.savingChapter) {
            return
        }
        setState { copy(savingChapter = true) }
        viewModelScope.launch {
            chapterRepository
                .setHomeChapter(chapter.id)
                .onSuccess { setState { copy(homeChapter = chapter) } }
                .onFailure { showFailure(it, SettingsMessage.ChapterFailed) }
            setState { copy(savingChapter = false) }
        }
    }

    private fun openPrivacyPolicy() {
        state.value.privacyPolicyUrl?.let { sendEffect(SettingsEffect.OpenUrl(it)) }
    }

    private fun deleteAccount() {
        if (state.value.deleting) {
            return
        }
        setState { copy(confirmDelete = false, deleting = true) }
        viewModelScope.launch {
            accountRepository.deleteAccount().onFailure {
                setState { copy(deleting = false) }
                showFailure(it, SettingsMessage.DeleteFailed)
            }
        }
    }

    private fun showFailure(
        error: DomainError,
        whenOffline: SettingsMessage,
    ) {
        sendEffect(SettingsEffect.ShowMessage(whenOffline.takeIf { error == DomainError.Network } ?: SettingsMessage.ServerFailed))
    }
}

private fun Chapter.toSettingsChapter(): SettingsChapter = SettingsChapter(id = id, name = name)
