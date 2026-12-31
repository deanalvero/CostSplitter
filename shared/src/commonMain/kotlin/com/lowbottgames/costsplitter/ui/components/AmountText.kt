package com.lowbottgames.costsplitter.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.lowbottgames.costsplitter.model.Money

@Composable
internal fun AmountText(
    amount: Money,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    Text(
        text = amount.format(currencySymbol),
        modifier = modifier,
        color = color,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1
    )
}

@Composable
internal fun BalanceText(
    balance: Money,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    AmountText(
        amount = balance,
        currencySymbol = currencySymbol,
        modifier = modifier,
        color = if (balance < Money.Zero) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primary
        }
    )
}
