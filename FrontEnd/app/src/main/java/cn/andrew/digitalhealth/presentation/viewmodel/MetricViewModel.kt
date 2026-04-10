package cn.andrew.digitalhealth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.domain.entity.Metric
import cn.andrew.digitalhealth.domain.entity.MetricPreferenceCategory
import cn.andrew.digitalhealth.domain.entity.MetricPreferenceItem
import cn.andrew.digitalhealth.domain.usecase.metric.AddManualBloodPressureUseCase
import cn.andrew.digitalhealth.domain.usecase.metric.AddManualMetricUseCase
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
    private val addManualBloodPressureUseCase: AddManualBloodPressureUseCase,
    private val addManualMetricUseCase: AddManualMetricUseCase,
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

    private val _isSubmittingManualMetric = MutableStateFlow(false)
    val isSubmittingManualMetric: StateFlow<Boolean> = _isSubmittingManualMetric.asStateFlow()

    private val _manualMetricMessage = MutableStateFlow<String?>(null)
    val manualMetricMessage: StateFlow<String?> = _manualMetricMessage.asStateFlow()

    private var cachedDomainMetrics: List<Metric> = emptyList()
    private var currentMemberId: Long? = null
    private var hasCustomizedMetricSelection = false

    init {
        loadMetricPreferences()
    }

    fun loadMemberMetrics(memberId: Long, limit: Int = 30) {
        currentMemberId = memberId
        viewModelScope.launch {
            try {
                val items = fetchMemberMetricsUseCase(memberId, limit)
                cachedDomainMetrics = items
                applyAutoSelectionIfNeeded(items)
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

    fun addManualMetric(metricName: String, metricValue: String, metricUnit: String?) {
        val memberId = currentMemberId
        if (memberId == null) {
            _manualMetricMessage.value = "当前成员信息未准备好"
            return
        }

        viewModelScope.launch {
            try {
                _isSubmittingManualMetric.value = true
                _manualMetricMessage.value = null
                addManualMetricUseCase(
                    memberId = memberId,
                    metricName = metricName,
                    metricValue = metricValue,
                    metricUnit = metricUnit?.trim()?.ifEmpty { null }
                )
                val items = fetchMemberMetricsUseCase(memberId, 30)
                cachedDomainMetrics = items
                applyAutoSelectionIfNeeded(items)
                _rawMetricsList.value = items.map { it.toDto() }
                _metricsList.value = buildSelectedMetricCards(items)
                _manualMetricMessage.value = "录入成功"
            } catch (e: Exception) {
                _manualMetricMessage.value = e.message ?: "录入失败"
            } finally {
                _isSubmittingManualMetric.value = false
            }
        }
    }

    fun addManualBloodPressure(systolicValue: String, diastolicValue: String) {
        val memberId = currentMemberId
        if (memberId == null) {
            _manualMetricMessage.value = "当前成员信息未准备好"
            return
        }

        viewModelScope.launch {
            try {
                _isSubmittingManualMetric.value = true
                _manualMetricMessage.value = null
                addManualBloodPressureUseCase(
                    memberId = memberId,
                    systolicValue = systolicValue,
                    diastolicValue = diastolicValue
                )
                val items = fetchMemberMetricsUseCase(memberId, 30)
                cachedDomainMetrics = items
                applyAutoSelectionIfNeeded(items)
                _rawMetricsList.value = items.map { it.toDto() }
                _metricsList.value = buildSelectedMetricCards(items)
                _manualMetricMessage.value = "录入成功"
            } catch (e: Exception) {
                _manualMetricMessage.value = e.message ?: "录入失败"
            } finally {
                _isSubmittingManualMetric.value = false
            }
        }
    }

    fun consumeManualMetricMessage() {
        _manualMetricMessage.value = null
    }

    fun saveEditedMetrics() {
        viewModelScope.launch {
            saveMetricPreferencesUseCase(_editCategories.value.toDomainPreferences())
        }
        hasCustomizedMetricSelection = true
        refreshMetricCards()
    }

    private fun loadMetricPreferences() {
        viewModelScope.launch {
            val savedPreferences = getMetricPreferencesUseCase()
            val defaultCategories = defaultEditCategories()
            val savedCategories = savedPreferences.toEditCategories()
            val categories = mergeCategoriesWithSavedState(defaultCategories, savedCategories)
            hasCustomizedMetricSelection = savedPreferences.isNotEmpty() && savedCategories != defaultCategories

            if (savedPreferences.isEmpty() || categories != savedCategories) {
                saveMetricPreferencesUseCase(categories.toDomainPreferences())
            }

            _editCategories.value = categories
            refreshMetricCards()
        }
    }

    private fun buildSelectedMetricCards(items: List<Metric>): List<MetricItem> {
        val configsToShow = if (hasCustomizedMetricSelection) {
            selectedMetricConfigs()
        } else {
            allMetricConfigs().filter { hasMetricData(items, it.title) }
                .ifEmpty { selectedMetricConfigs() }
        }

        return configsToShow.map { config ->
            if (config.title == "血压") buildBloodPressureCard(items, config)
            else buildRegularMetricCard(items, config)
        }
    }

    private fun allMetricConfigs(): List<SelectedMetricConfig> {
        return _editCategories.value
            .flatMap { it.items }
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
            .distinctBy { it.title }
    }

    private fun selectedMetricConfigs(): List<SelectedMetricConfig> {
        return allMetricConfigs()
            .filter { config ->
                _editCategories.value
                    .flatMap { it.items }
                    .any { it.isSelected && normalizeMetricName(it.name) == config.title }
            }
    }

    private fun normalizeMetricName(name: String): String {
        return when {
            name.startsWith("血糖") -> "血糖"
            name.startsWith("血压") -> "血压"
            name.startsWith("血氧") -> "血氧"
            name.startsWith("心率") -> "心率"
            name.startsWith("体温") -> "体温"
            else -> name
        }
    }

    private fun hasMetricData(items: List<Metric>, metricTitle: String): Boolean {
        return if (metricTitle == "血压") {
            val systolic = items.find { it.title == "收缩压" }
            val diastolic = items.find { it.title == "舒张压" }
            systolic?.values?.isNotEmpty() == true || diastolic?.values?.isNotEmpty() == true
        } else {
            items.find { it.title == metricTitle }?.values?.isNotEmpty() == true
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

    private fun applyAutoSelectionIfNeeded(items: List<Metric>) {
        if (hasCustomizedMetricSelection) {
            return
        }

        val configsToShow = allMetricConfigs().filter { hasMetricData(items, it.title) }
        if (configsToShow.isEmpty()) {
            return
        }

        val selectedTitles = configsToShow.map { it.title }.toSet()
        _editCategories.value = _editCategories.value.map { category ->
            category.copy(
                items = category.items.map { item ->
                    item.copy(isSelected = selectedTitles.contains(normalizeMetricName(item.name)))
                }
            )
        }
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

    private fun mergeCategoriesWithSavedState(
        defaults: List<EditCategory>,
        saved: List<EditCategory>
    ): List<EditCategory> {
        if (saved.isEmpty()) return defaults

        val selectedStateByName = saved
            .flatMap { it.items }
            .associate { item -> item.name to item.isSelected }

        return defaults.map { category ->
            category.copy(
                items = category.items.map { item ->
                    item.copy(isSelected = selectedStateByName[item.name] ?: item.isSelected)
                }
            )
        }
    }

    private fun defaultEditCategories(): List<EditCategory> {
        return listOf(
            EditCategory(
                id = "1",
                name = "心血管",
                items = listOf(
                    EditMetricItem("1-1", "血压", true),
                    EditMetricItem("1-2", "血糖", true),
                    EditMetricItem("1-3", "甘油三酯", true),
                    EditMetricItem("1-4", "总胆固醇", true),
                    EditMetricItem("1-5", "高密度脂蛋白胆固醇", false),
                    EditMetricItem("1-6", "低密度脂蛋白胆固醇", false),
                    EditMetricItem("1-7", "载脂蛋白A1", false),
                    EditMetricItem("1-8", "载脂蛋白B", false),
                    EditMetricItem("1-9", "脂蛋白A", false)
                )
            ),
            EditCategory(
                id = "2",
                name = "肝脏",
                items = listOf(
                    EditMetricItem("2-1", "γ-谷氨酰基转移酶", false),
                    EditMetricItem("2-2", "总胆红素", false),
                    EditMetricItem("2-3", "直接胆红素", false),
                    EditMetricItem("2-4", "间接胆红素", false),
                    EditMetricItem("2-5", "丙氨酸氨基转移酶", false),
                    EditMetricItem("2-6", "天门冬氨酸氨基转移酶", false),
                    EditMetricItem("2-7", "总蛋白", false),
                    EditMetricItem("2-8", "白蛋白", false),
                    EditMetricItem("2-9", "球蛋白", false)
                )
            ),
            EditCategory(
                id = "3",
                name = "肾脏",
                items = listOf(
                    EditMetricItem("3-1", "肌酐", false),
                    EditMetricItem("3-2", "尿素氮", false),
                    EditMetricItem("3-3", "尿酸", false),
                    EditMetricItem("3-4", "尿白蛋白/肌酐比值", false),
                    EditMetricItem("3-5", "肾小球滤过率", false)
                )
            ),
            EditCategory(
                id = "4",
                name = "血液",
                items = listOf(
                    EditMetricItem("4-1", "血红细胞数目", false),
                    EditMetricItem("4-2", "白细胞计数", false),
                    EditMetricItem("4-3", "淋巴细胞绝对值", false),
                    EditMetricItem("4-4", "嗜中性粒细胞百分比", false),
                    EditMetricItem("4-5", "单核细胞百分比", false),
                    EditMetricItem("4-6", "嗜酸性粒细胞百分比", false),
                    EditMetricItem("4-7", "嗜碱性粒细胞百分比", false),
                    EditMetricItem("4-8", "嗜中性粒细胞绝对值", false),
                    EditMetricItem("4-9", "单核细胞绝对值", false),
                    EditMetricItem("4-10", "嗜酸性粒细胞绝对值", false),
                    EditMetricItem("4-11", "嗜碱性粒细胞绝对值", false),
                    EditMetricItem("4-12", "平均红细胞血红蛋白含量", false),
                    EditMetricItem("4-13", "红细胞分布宽度标准差", false),
                    EditMetricItem("4-14", "血红蛋白浓度", false),
                    EditMetricItem("4-15", "血小板", false),
                    EditMetricItem("4-16", "红细胞比容", false),
                    EditMetricItem("4-17", "淋巴细胞百分比", false),
                    EditMetricItem("4-18", "平均红细胞血红蛋白浓度", false),
                    EditMetricItem("4-19", "平均红细胞体积", false)
                )
            ),
            EditCategory(
                id = "5",
                name = "其他",
                items = listOf(
                    EditMetricItem("5-1", "体质指数", true),
                    EditMetricItem("5-2", "身高", false),
                    EditMetricItem("5-3", "体重", true),
                    EditMetricItem("5-4", "头围", false)
                )
            )
        )
    }

    private data class SelectedMetricConfig(
        val title: String,
        val defaultUnit: String
    )
}
