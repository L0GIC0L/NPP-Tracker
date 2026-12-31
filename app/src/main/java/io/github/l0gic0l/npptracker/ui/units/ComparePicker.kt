package io.github.l0gic0l.npptracker.ui.units

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.ui.components.UnitLine
import io.github.l0gic0l.npptracker.ui.components.unitSupportingText
import io.github.l0gic0l.npptracker.ui.theme.corner

/** Asks which of [units] to put on the same chart. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ComparePicker(units: List<ReactorUnit>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(units, query) { units.filter { it.name.contains(query.trim(), ignoreCase = true) } }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.compare_with), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                query, { query = it },
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                placeholder = { Text(stringResource(R.string.compare_search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = corner(28.dp),
            )
            LazyColumn {
                items(found, key = { it.name }) { unit ->
                    UnitLine(unit, unitSupportingText(unit.status, unit.reactor), Modifier.clip(corner(16.dp)).clickable { onPick(unit.name) }.padding(vertical = 8.dp))
                }
            }
        }
    }
}
