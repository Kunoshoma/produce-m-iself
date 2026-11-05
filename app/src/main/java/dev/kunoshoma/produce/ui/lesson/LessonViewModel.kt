package dev.kunoshoma.produce.ui.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.kunoshoma.produce.data.db.ActiveLessonEntity
import dev.kunoshoma.produce.data.settings.Settings
import dev.kunoshoma.produce.domain.ProduceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LessonViewModel @Inject constructor(private val repo: ProduceRepository) : ViewModel() {
    /** null = 読み込み中。Loaded(null) = 進行中のレッスンなし。 */
    val lesson: StateFlow<Loaded?> = repo.activeLessonFlow
        .map { Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 軸の表示名は設定で変えられる（SPEC 3.1）。null = まだ読めていない。 */
    val settings: StateFlow<Settings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 「ながら OK」の切り替え（音楽を流しながら等）。 */
    fun setAllowApps(allow: Boolean) = viewModelScope.launch { repo.setLessonAllowApps(allow) }

    data class Loaded(val lesson: ActiveLessonEntity?)
}
