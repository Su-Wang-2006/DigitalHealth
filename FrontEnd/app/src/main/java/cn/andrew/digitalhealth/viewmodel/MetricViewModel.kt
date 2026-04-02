package cn.andrew.digitalhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.data.model.EditCategory
import cn.andrew.digitalhealth.data.model.EditMetricItem
import cn.andrew.digitalhealth.data.model.MetricItem
import cn.andrew.digitalhealth.metric.MetricItemDto
import cn.andrew.digitalhealth.data.model.MetricValue
import cn.andrew.digitalhealth.data.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MetricViewModel : ViewModel() {

    // 主页卡片用（只截取最新的2条）
    private val _metricsList = MutableStateFlow<List<MetricItem>>(emptyList())
    val metricsList: StateFlow<List<MetricItem>> = _metricsList.asStateFlow()

    // 详情页画图用（全量原始数据）
    private val _rawMetricsList = MutableStateFlow<List<MetricItemDto>>(emptyList())
    val rawMetricsList: StateFlow<List<MetricItemDto>> = _rawMetricsList.asStateFlow()

    private val _editCategories = MutableStateFlow<List<EditCategory>>(emptyList())
    val editCategories: StateFlow<List<EditCategory>> = _editCategories.asStateFlow()

    private val _selectedCategoryIndex = MutableStateFlow(0)
    val selectedCategoryIndex: StateFlow<Int> = _selectedCategoryIndex.asStateFlow()

    init {
        loadEditMockData()
    }

    // limit=30 保证后端返回足够的数据画折线图
    fun loadMemberMetrics(memberId: Long, limit: Int = 30) {
        viewModelScope.launch {
            try {
                // 注意：如果你的 ApiService 还没加 limit 参数，会在这里报错，加上即可
                val response = RetrofitClient.apiService.getMemberMetrics(memberId, limit)
                if (response.code == 200) {
                    val items = response.data?.items.orEmpty()

                    // 1. 保存全量原始数据给详情页
                    _rawMetricsList.value = items

                    // 2. 主页只展示编辑页已选中的指标；无数据时补占位卡片
                    _metricsList.value = buildSelectedMetricCards(items)
                } else {
                    _metricsList.value = emptyList()
                    _rawMetricsList.value = emptyList()
                }
            } catch (_: Exception) {
                _metricsList.value = emptyList()
                _rawMetricsList.value = emptyList()
            }
        }
    }

    private fun loadEditMockData() {
        _editCategories.value = listOf(
            EditCategory(
                id = "1", name = "血管", items = listOf(
                    EditMetricItem("1-1", "血糖mmol/L", true),
                    EditMetricItem("1-2", "血压mmHg", true),
                    EditMetricItem("1-3", "血氧（%）", true),
                    EditMetricItem("1-4", "心率", true),
                    EditMetricItem("1-5", "体温(℃)", false)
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

    fun selectCategory(index: Int) {
        _selectedCategoryIndex.value = index
    }

    fun toggleMetricSelection(categoryId: String, itemId: String) {
        _editCategories.update { currentCategories ->
            currentCategories.map { category ->
                if (category.id == categoryId) {
                    category.copy(items = category.items.map { item ->
                        if (item.id == itemId) item.copy(isSelected = !item.isSelected) else item
                    })
                } else {
                    category
                }
            }
        }
        refreshMetricCards()
    }

    fun saveEditedMetrics() {
        refreshMetricCards()
    }

    private fun buildSelectedMetricCards(items: List<MetricItemDto>): List<MetricItem> {
        return selectedMetricConfigs().map { config ->
            if (config.title == "血压") {
                buildBloodPressureCard(items, config)
            } else {
                buildRegularMetricCard(items, config)
            }
        }
    }

    private fun selectedMetricConfigs(): List<SelectedMetricConfig> {
        return _editCategories.value
            .flatMap { category -> category.items }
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

    private fun buildRegularMetricCard(
        items: List<MetricItemDto>,
        config: SelectedMetricConfig
    ): MetricItem {
        val dto = items.find { it.metricName == config.title }
        val values = dto?.values.orEmpty().take(2).map { v ->
            MetricValue(
                label = v.time?.take(10) ?: "",
                value = v.value ?: "-"
            )
        }.ifEmpty {
            listOf(MetricValue(label = "", value = "-"))
        }

        return MetricItem(
            title = config.title,
            unit = dto?.unit ?: config.defaultUnit,
            values = values
        )
    }

    private fun buildBloodPressureCard(
        items: List<MetricItemDto>,
        config: SelectedMetricConfig
    ): MetricItem {
        val systolic = items.find { it.metricName == "收缩压" }
        val diastolic = items.find { it.metricName == "舒张压" }
        val pointCount = minOf(
            maxOf(systolic?.values?.size ?: 0, diastolic?.values?.size ?: 0, 1),
            2
        )

        val values = (0 until pointCount).map { index ->
            val sysValue = systolic?.values?.getOrNull(index)?.value ?: "-"
            val diaValue = diastolic?.values?.getOrNull(index)?.value ?: "-"
            val label = systolic?.values?.getOrNull(index)?.time?.take(10)
                ?: diastolic?.values?.getOrNull(index)?.time?.take(10)
                ?: ""

            MetricValue(
                label = label,
                value = "${sysValue}/${diaValue}"
            )
        }

        return MetricItem(
            title = config.title,
            unit = systolic?.unit ?: diastolic?.unit ?: config.defaultUnit,
            values = values
        )
    }

    private data class SelectedMetricConfig(
        val title: String,
        val defaultUnit: String
    )

    private fun refreshMetricCards() {
        _metricsList.value = buildSelectedMetricCards(_rawMetricsList.value)
    }
}
