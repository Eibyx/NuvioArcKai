package com.nuvio.tv.ui.screens.addon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.addon.AddonSpeed
import com.nuvio.tv.core.addon.AddonSpeedMeter
import com.nuvio.tv.domain.model.Addon
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Measures the add-ons one after the other: together they would slow each other down. */
@HiltViewModel
class AddonSpeedViewModel @Inject constructor(private val meter: AddonSpeedMeter) : ViewModel() {
    private val _speeds = MutableStateFlow(meter.known())
    val speeds: StateFlow<Map<String, AddonSpeed>> = _speeds.asStateFlow()

    /** Which one is being asked and how many there are, or null when it is not measuring. */
    private val _measuring = MutableStateFlow<Pair<Int, Int>?>(null)
    val measuring: StateFlow<Pair<Int, Int>?> = _measuring.asStateFlow()

    private var job: Job? = null

    fun measure(addons: List<Addon>) {
        if (addons.isEmpty()) return
        job?.cancel()
        job = viewModelScope.launch {
            try {
                addons.forEachIndexed { index, addon ->
                    _measuring.value = index + 1 to addons.size
                    val speed = meter.measure(addon)
                    _speeds.update { it + (AddonSpeed.keyOf(addon) to speed) }
                }
            } finally {
                _measuring.value = null
            }
        }
    }

    fun stop() {
        job?.cancel()
    }
}
