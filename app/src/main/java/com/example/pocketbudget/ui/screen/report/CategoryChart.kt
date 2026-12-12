package com.example.pocketbudget.ui.screen.report

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent

// one column per category (adapted from ForecastChart in the WeatherApp homework)
@Composable
fun CategoryChart(totals: List<CategoryTotal>, modifier: Modifier = Modifier) {
    // holds the chart's data; Vico redraws when it changes
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(totals) {
        modelProducer.runTransaction {
            columnModel { series(totals.map { it.spent }) }
        }
    }

    val column = rememberLineComponent(
        fill = Fill(MaterialTheme.colorScheme.primary),
        thickness = 22.dp,
        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
    )

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(
                columnProvider = ColumnCartesianLayer.ColumnProvider.series(column)
            ),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(
                // x = 0, 1, 2... -> category emoji
                valueFormatter = CartesianValueFormatter { _, x, _ ->
                    totals.getOrNull(x.toInt())?.category?.emoji ?: ""
                }
            ),
        ),
        modelProducer = modelProducer,
        modifier = modifier
    )
}
