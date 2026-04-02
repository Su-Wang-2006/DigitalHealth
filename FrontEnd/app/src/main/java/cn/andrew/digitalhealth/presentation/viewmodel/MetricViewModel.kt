package cn.andrew.digitalhealth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.domain.entity.Metric
import cn.andrew.digitalhealth.domain.entity.MetricPreferenceCategory
import cn.andrew.digitalhealth.domain.entity.MetricPreferenceItem
import cn.andrew.digitalhealth.domain.usecase.metric.FetchMemberMetricsUseCase
import cn.andrew.digitalhealth.domain.usecase.metric.GetMetricPreferencesUseCase
import cn.andrew.digitalhealth.domain.usecase.metric.SaveMetricPreferencesUseCase
import cn.andrew.digitalhealth.presentation.model.EditCategory
import cn.andrew.digitalhealth.presentation.model.EditMetricItem
import cn.andrew.digitalhealth.presentation.model.MetricItem
import cn.andrew.digitalhealth.presentation.model.MetricItemDto
import cn.andrew.digitalhealth.presentation.model.MetricValue
import cn.andrew.digitalhealth.presentation.model.MetricValueDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MetricViewModel @Inject constructor(
    private val fetchMemberMetricsUseCase: FetchMemberMetricsUseCase,
    private val getMetricPreferencesUseCase: GetMetricPreferencesUseCase,
    private val saveMetricPreferencesUseCase: SaveMetricPreferencesUseCase
) : ViewModel() {

    private val _metricsList = MutableStateFlow<List<MetricItem>>(emptyList())
    val metricsList: StateFlow<List<MetricItem>> = _metricsList.asStateFlow()

    private val _rawMetricsList = MutableStateFlow<List<MetricItemDto>>(emptyList())
    val rawMetricsList: StateFlow<List<MetricItemDto>> = _rawMetricsList.asStateFlow()

    private val _editCategories = MutableStateFlow<List<EditCategory>>(emptyList())
    val editCategories: StateFlow<List<EditCategory>> = _editCategories.asStateFlow()

    private val _selectedCategoryIndex = MutableStateFlow(0)
    val selectedCategoryIndex: StateFlow<Int> = _selectedCategoryIndex.asStateFlow()

    private var cachedDomainMetrics: List<Metric> = emptyList()

    init {
        loadMetricPreferences()
    }

    fun loadMemberMetrics(memberId: Long, limit: Int = 30) {
        viewModelScope.launch {
            try {
                val items = fetchMemberMetricsUseCase(memberId, limit)
                cachedDomainMetrics = items
                _rawMetricsList.value = items.map { it.toDto() }
                _metricsList.value = buildSelectedMetricCards(items)
            } catch (_: Exception) {
                cachedDomainMetrics = emptyList()
                _metricsList.value = emptyList()
                _rawMetricsList.value = emptyList()
            }
        }
    }

    fun selectCategory(index: Int) {
        _selectedCategoryIndex.value = index
    }

    fun toggleMetricSelection(categoryId: String, itemId: String) {
        _editCategories.update { categories ->
            categories.map { category ->
                if (category.id == categoryId) {
                    category.copy(
                        items = category.items.map { item ->
                            if (item.id == itemId) item.copy(isSelected = !item.isSelected) else item
                        }
                    )
                } else {
                    category
                }
            }
        }
        refreshMetricCards()
    }

    fun saveEditedMetrics() {
        viewModelScope.launch {
            saveMetricPreferencesUseCase(_editCategories.value.toDomainPreferences())
        }
        refreshMetricCards()
    }

    private fun loadMetricPreferences() {
        viewModelScope.launch {
            val savedPreferences = getMetricPreferencesUseCase()
            val categories = if (savedPreferences.isNotEmpty()) {
                savedPreferences.toEditCategories()
            } else {
                defaultEditCategories().also { defaults ->
                    saveMetricPreferencesUseCase(defaults.toDomainPreferences())
                }
            }
            _editCategories.value = categories
            refreshMetricCards()
        }
    }

    private fun buildSelectedMetricCards(items: List<Metric>): List<MetricItem> {
        return selectedMetricConfigs().map { config ->
            if (config.title == "血压") buildBloodPressureCard(items, config)
            else buildRegularMetricCard(items, config)
        }
    }

    private fun selectedMetricConfigs(): List<SelectedMetricConfig> {
        return _editCategories.value
            .flatMap { it.items }
            .filter { it.isSelected }
            .map { item ->
                when {
                    item.name.startsWith("血糖") -> SelectedMetricConfig("血糖", "mmol/L")
                    item.name.startsWith("血压") -> SelectedMetricConfig("血压", "mmHg")
                    item.name.startsWith("血氧") -> SelectedMetricConfig("血氧", "%")
                    item.name.startsWith("心率") -> SelectedMetricConfig("心率", "")
                    item.name.startsWith("体温") -> SelectedMetricConfig("体温", "℃")
                    else -> SelectedMetricConfig(item.name, "")
                }
            }
    }

    private fun buildRegularMetricCard(items: List<Metric>, config: SelectedMetricConfig): MetricItem {
        val metric = items.find { it.title == config.title }
        val values = metric?.values.orEmpty()
            .take(2)
            .map { MetricValue(it.label, it.value) }
            .ifEmpty { listOf(MetricValue("", "-")) }

        return MetricItem(
            title = config.title,
            unit = metric?.unit?.ifEmpty { config.defaultUnit } ?: config.defaultUnit,
            values = values
        )
    }

    private fun buildBloodPressureCard(items: List<Metric>, config: SelectedMetricConfig): MetricItem {
        val systolic = items.find { it.title == "收缩压" }
        val diastolic = items.find { it.title == "舒张压" }
        val pointCount = minOf(maxOf(systolic?.values?.size ?: 0, diastolic?.values?.size ?: 0, 1), 2)

        val values = (0 until pointCount).map { index ->
            val sysValue = systolic?.values?.getOrNull(index)?.value ?: "-"
            val diaValue = diastolic?.values?.getOrNull(index)?.value ?: "-"
            val label = systolic?.values?.getOrNull(index)?.label
                ?: diastolic?.values?.getOrNull(index)?.label
                ?: ""
            MetricValue(label, "$sysValue/$diaValue")
        }

        return MetricItem(
            title = config.title,
            unit = systolic?.unit?.ifEmpty { config.defaultUnit }
                ?: diastolic?.unit?.ifEmpty { config.defaultUnit }
                ?: config.defaultUnit,
            values = values
        )
    }

    private fun refreshMetricCards() {
        _metricsList.value = buildSelectedMetricCards(cachedDomainMetrics)
    }

    private fun Metric.toDto(): MetricItemDto = MetricItemDto(
        metricName = title,
        unit = unit,
        values = values.map { MetricValueDto(value = it.value, time = it.label) }
    )

    private fun List<MetricPreferenceCategory>.toEditCategories(): List<EditCategory> {
        return map { category ->
            EditCategory(
                id = category.id,
                name = category.name,
                items = category.items.map { item ->
                    EditMetricItem(
                        id = item.id,
                        name = item.name,
                        isSelected = item.isSelected
                    )
                }
            )
        }
    }

    private fun List<EditCategory>.toDomainPreferences(): List<MetricPreferenceCategory> {
        return map { category ->
            MetricPreferenceCategory(
                id = category.id,
                name = category.name,
                items = category.items.map { item ->
                    MetricPreferenceItem(
                        id = item.id,
                        name = item.name,
                        isSelected = item.isSelected
                    )
                }
            )
        }
    }

    private fun defaultEditCategories(): List<EditCategory> {
        return listOf(
            EditCategory(
                id = "1",
                name = "血液",
                items = listOf(
                    EditMetricItem("1-1", "血糖", true),
                    EditMetricItem("1-2", "血压", true),
                    EditMetricItem("1-3", "血氧", true),
                    EditMetricItem("1-4", "心率", true),
                    EditMetricItem("1-5", "体温", false)
                )
            ),
            EditCategory(
                id = "2",
                name = "肾脏",
                items = listOf(EditMetricItem("2-1", "尿酸", false))
            ),
            EditCategory(id = "3", name = "肝脏", items = emptyList()),
            EditCategory(id = "4", name = "胃部", items = emptyList()),
            EditCategory(id = "5", name = "胆囊", items = emptyList())
        )
    }

    private data class SelectedMetricConfig(
        val title: String,
        val defaultUnit: String
    )
}
