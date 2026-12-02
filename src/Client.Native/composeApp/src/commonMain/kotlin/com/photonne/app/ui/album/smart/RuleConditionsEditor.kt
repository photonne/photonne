package com.photonne.app.ui.album.smart

import com.photonne.app.ui.error.ErrorBanner
import com.photonne.app.data.error.UiError
import com.photonne.app.ui.theme.FieldGroupLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_accept
import com.photonne.app.resources.action_apply
import com.photonne.app.resources.action_cancel
import com.photonne.app.resources.action_clear
import com.photonne.app.resources.action_remove
import com.photonne.app.resources.folders_scope_personal
import com.photonne.app.resources.folders_scope_shared
import com.photonne.app.resources.search_no_results
import com.photonne.app.resources.smart_album_add_condition
import com.photonne.app.resources.smart_album_cond_dates
import com.photonne.app.resources.smart_album_cond_folders
import com.photonne.app.resources.smart_album_cond_objects
import com.photonne.app.resources.smart_album_cond_people
import com.photonne.app.resources.smart_album_cond_scenes
import com.photonne.app.resources.smart_album_conditions_empty
import com.photonne.app.resources.smart_album_conditions_section
import com.photonne.app.resources.smart_album_date_from
import com.photonne.app.resources.smart_album_date_to
import com.photonne.app.resources.smart_album_folders_empty
import com.photonne.app.resources.smart_album_folders_include_sub
import com.photonne.app.resources.smart_album_match_all
import com.photonne.app.resources.smart_album_match_all_together
import com.photonne.app.resources.smart_album_match_any
import com.photonne.app.resources.smart_album_match_section
import com.photonne.app.resources.smart_album_cond_media_type
import com.photonne.app.resources.smart_album_media_type_photos
import com.photonne.app.resources.smart_album_media_type_videos
import com.photonne.app.resources.smart_album_no_selection
import com.photonne.app.resources.smart_album_preview_calculating
import com.photonne.app.resources.smart_album_preview_count
import com.photonne.app.resources.smart_album_search_folder
import com.photonne.app.resources.smart_album_search_object
import com.photonne.app.resources.smart_album_search_person
import com.photonne.app.resources.smart_album_search_scene
import com.photonne.app.resources.smart_album_summary_date_from
import com.photonne.app.resources.smart_album_summary_date_none
import com.photonne.app.resources.smart_album_summary_date_range
import com.photonne.app.resources.smart_album_summary_date_to
import com.photonne.app.resources.smart_album_date_mode_between
import com.photonne.app.resources.smart_album_date_mode_last
import com.photonne.app.resources.smart_album_window_amount
import com.photonne.app.resources.smart_album_window_days
import com.photonne.app.resources.smart_album_window_hint
import com.photonne.app.resources.smart_album_window_months
import com.photonne.app.resources.smart_album_window_years
import com.photonne.app.resources.smart_album_summary_last_days
import com.photonne.app.resources.smart_album_summary_last_months
import com.photonne.app.resources.smart_album_summary_last_years
import com.photonne.app.ui.util.SegmentOption
import com.photonne.app.ui.util.SegmentedChoiceRow
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.pluralStringResource
import com.photonne.app.resources.smart_album_summary_folders
import com.photonne.app.resources.smart_album_summary_people_all
import com.photonne.app.resources.smart_album_summary_people_any
import com.photonne.app.ui.folder.FolderNode
import com.photonne.app.ui.folder.collectFolderIds
import com.photonne.app.ui.folder.filterFolderTree
import com.photonne.app.ui.folder.folderGroup
import com.photonne.app.ui.folder.toggleMember
import coil3.compose.AsyncImage
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.theme.IconSize
import com.photonne.app.ui.theme.PhotonneIcons
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import com.photonne.app.ui.theme.Spacing
import com.photonne.app.ui.theme.SheetHeader
import com.photonne.app.ui.theme.CompactPrimaryButton
import com.photonne.app.ui.theme.CompactSecondaryButton
import com.photonne.app.ui.theme.SheetActions
import com.photonne.app.ui.theme.PickerField
import com.photonne.app.ui.theme.SheetOptionRow

internal enum class EditorSheet { Menu, People, Folders, Scenes, Objects, Dates, MediaType }

/**
 * The reusable condition builder: the "Coincidir con" (Todas/Cualquiera) toggle,
 * the editable condition list, the "Añadir condición" sheets (people / folders /
 * dates / scenes / objects), and the live "N fotos coinciden" preview strip.
 * Extracted from the smart-album editor so it also backs the
 * "Para organizar → Mover por condiciones" screen. State and preview are hoisted;
 * this composable only owns which sheet is currently open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleConditionsEditor(
    conditions: List<SmartCondition>,
    matchAll: Boolean,
    pickers: SmartPickerData,
    baseUrl: String,
    previewCount: Int?,
    previewSampleIds: List<String>,
    isPreviewing: Boolean,
    onSetMatchAll: (Boolean) -> Unit,
    onUpsertCondition: (SmartCondition) -> Unit,
    onRemoveCondition: (String) -> Unit,
    onPeopleQuery: (String) -> Unit,
    onSceneQuery: (String) -> Unit,
    onObjectQuery: (String) -> Unit,
    onEnsureFolders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by remember { mutableStateOf<EditorSheet?>(null) }
    val activeConditions = conditions.filterNot { it.isEmpty }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // Coincidir con: Todas (AND) / Cualquiera (OR)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FieldGroupLabel(stringResource(Res.string.smart_album_match_section))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilterChip(
                    selected = matchAll,
                    onClick = { onSetMatchAll(true) },
                    label = { Text(stringResource(Res.string.smart_album_match_all)) },
                )
                FilterChip(
                    selected = !matchAll,
                    onClick = { onSetMatchAll(false) },
                    label = { Text(stringResource(Res.string.smart_album_match_any)) },
                )
            }
        }

        // Condiciones
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FieldGroupLabel(stringResource(Res.string.smart_album_conditions_section))
            if (conditions.isEmpty()) {
                Text(
                    stringResource(Res.string.smart_album_conditions_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                conditions.forEach { condition ->
                    ConditionRow(
                        condition = condition,
                        onEdit = {
                            sheet = when (condition) {
                                is SmartCondition.People -> EditorSheet.People
                                is SmartCondition.Folders -> EditorSheet.Folders
                                is SmartCondition.Scenes -> EditorSheet.Scenes
                                is SmartCondition.Objects -> EditorSheet.Objects
                                is SmartCondition.DateRange -> EditorSheet.Dates
                                is SmartCondition.MediaType -> EditorSheet.MediaType
                            }
                        },
                        onRemove = { onRemoveCondition(condition.key) },
                    )
                }
            }
            TextButton(onClick = { sheet = EditorSheet.Menu }) {
                Icon(PhotonneIcons.Add, contentDescription = null)
                Spacer(Modifier.width(Spacing.sm))
                Text(stringResource(Res.string.smart_album_add_condition))
            }
        }

        // Preview
        SmartPreviewSection(
            count = previewCount,
            sampleIds = previewSampleIds,
            isPreviewing = isPreviewing,
            hasConditions = activeConditions.isNotEmpty(),
            baseUrl = baseUrl,
        )
    }

    // ── Bottom sheets ────────────────────────────────────────────────────────
    // Load only the source of the picker that just opened (empty query = default
    // top-N); reopening a loaded picker keeps its previous results/query.
    LaunchedEffect(sheet) {
        when (sheet) {
            // A failed load isn't "loaded": reopening the picker asks again.
            EditorSheet.People -> pickers.people.let { if (!it.loadedOnce || it.error != null) onPeopleQuery(it.query) }
            EditorSheet.Scenes -> pickers.scenes.let { if (!it.loadedOnce || it.error != null) onSceneQuery(it.query) }
            EditorSheet.Objects -> pickers.objects.let { if (!it.loadedOnce || it.error != null) onObjectQuery(it.query) }
            EditorSheet.Folders -> onEnsureFolders()
            else -> Unit
        }
    }

    when (sheet) {
        EditorSheet.Menu -> AddConditionMenuSheet(
            onDismiss = { sheet = null },
            onPick = { sheet = it },
        )
        EditorSheet.People -> PeopleSelectSheet(
            results = pickers.people,
            baseUrl = baseUrl,
            existing = conditions.filterIsInstance<SmartCondition.People>().firstOrNull(),
            onQueryChange = onPeopleQuery,
            onDismiss = { sheet = null },
            onConfirm = { onUpsertCondition(it); sheet = null },
        )
        EditorSheet.Folders -> FolderSelectSheet(
            roots = pickers.folderRoots,
            all = pickers.folders,
            isLoading = pickers.foldersLoading,
            error = pickers.foldersError,
            onRetry = onEnsureFolders,
            existing = conditions.filterIsInstance<SmartCondition.Folders>().firstOrNull(),
            onDismiss = { sheet = null },
            onConfirm = { onUpsertCondition(it); sheet = null },
        )
        EditorSheet.Scenes -> LabelSelectSheet(
            title = stringResource(Res.string.smart_album_cond_scenes),
            placeholder = stringResource(Res.string.smart_album_search_scene),
            results = pickers.scenes,
            baseUrl = baseUrl,
            existingLabels = conditions.filterIsInstance<SmartCondition.Scenes>().firstOrNull()?.labels ?: emptyList(),
            onQueryChange = onSceneQuery,
            onDismiss = { sheet = null },
            onConfirm = { labels ->
                // copy() keeps a "todas" match loaded from an existing rule.
                val existing = conditions.filterIsInstance<SmartCondition.Scenes>().firstOrNull()
                onUpsertCondition(existing?.copy(labels = labels) ?: SmartCondition.Scenes(labels))
                sheet = null
            },
        )
        EditorSheet.Objects -> LabelSelectSheet(
            title = stringResource(Res.string.smart_album_cond_objects),
            placeholder = stringResource(Res.string.smart_album_search_object),
            results = pickers.objects,
            baseUrl = baseUrl,
            existingLabels = conditions.filterIsInstance<SmartCondition.Objects>().firstOrNull()?.labels ?: emptyList(),
            onQueryChange = onObjectQuery,
            onDismiss = { sheet = null },
            onConfirm = { labels ->
                // copy() keeps a "todas" match loaded from an existing rule.
                val existing = conditions.filterIsInstance<SmartCondition.Objects>().firstOrNull()
                onUpsertCondition(existing?.copy(labels = labels) ?: SmartCondition.Objects(labels))
                sheet = null
            },
        )
        EditorSheet.Dates -> DateRangeSheet(
            existing = conditions.filterIsInstance<SmartCondition.DateRange>().firstOrNull(),
            onDismiss = { sheet = null },
            onConfirm = { onUpsertCondition(it); sheet = null },
        )
        EditorSheet.MediaType -> MediaTypeSheet(
            existing = conditions.filterIsInstance<SmartCondition.MediaType>().firstOrNull(),
            onDismiss = { sheet = null },
            onConfirm = { onUpsertCondition(it); sheet = null },
        )
        null -> Unit
    }
}


@Composable
private fun ConditionRow(
    condition: SmartCondition,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onEdit),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(condition.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(condition.title(), style = MaterialTheme.typography.titleSmall)
                Text(
                    condition.summary(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(PhotonneIcons.Close, contentDescription = stringResource(Res.string.action_remove))
            }
        }
    }
}

private fun SmartCondition.icon(): ImageVector = when (this) {
    is SmartCondition.People -> PhotonneIcons.Person
    is SmartCondition.Folders -> PhotonneIcons.Folder
    is SmartCondition.DateRange -> Icons.Outlined.DateRange
    is SmartCondition.Scenes -> Icons.Outlined.Image
    is SmartCondition.Objects -> Icons.Outlined.Category
    is SmartCondition.MediaType -> PhotonneIcons.Videos
}

@Composable
private fun SmartCondition.title(): String = when (this) {
    is SmartCondition.People -> stringResource(Res.string.smart_album_cond_people)
    is SmartCondition.Folders -> stringResource(Res.string.smart_album_cond_folders)
    is SmartCondition.DateRange -> stringResource(Res.string.smart_album_cond_dates)
    is SmartCondition.Scenes -> stringResource(Res.string.smart_album_cond_scenes)
    is SmartCondition.Objects -> stringResource(Res.string.smart_album_cond_objects)
    is SmartCondition.MediaType -> stringResource(Res.string.smart_album_cond_media_type)
}

@Composable
private fun SmartCondition.summary(): String = when (this) {
    is SmartCondition.People -> {
        val names = people.joinToString(", ") { it.name }
        if (people.isEmpty()) stringResource(Res.string.smart_album_no_selection)
        else stringResource(
            if (matchAll) Res.string.smart_album_summary_people_all else Res.string.smart_album_summary_people_any,
            names,
        )
    }
    is SmartCondition.Folders ->
        if (folders.isEmpty()) stringResource(Res.string.smart_album_no_selection)
        else stringResource(Res.string.smart_album_summary_folders, folders.joinToString(", ") { it.name })
    is SmartCondition.DateRange -> when {
        window != null -> pluralStringResource(
            when (window!!.period) {
                RollingWindow.Period.Days -> Res.plurals.smart_album_summary_last_days
                RollingWindow.Period.Months -> Res.plurals.smart_album_summary_last_months
                RollingWindow.Period.Years -> Res.plurals.smart_album_summary_last_years
            },
            window!!.amount,
            window!!.amount
        )
        from != null && to != null -> stringResource(Res.string.smart_album_summary_date_range, from!!, to!!)
        from != null -> stringResource(Res.string.smart_album_summary_date_from, from!!)
        to != null -> stringResource(Res.string.smart_album_summary_date_to, to!!)
        else -> stringResource(Res.string.smart_album_summary_date_none)
    }
    is SmartCondition.Scenes -> if (labels.isEmpty()) stringResource(Res.string.smart_album_no_selection) else labels.joinToString(", ")
    is SmartCondition.Objects -> if (labels.isEmpty()) stringResource(Res.string.smart_album_no_selection) else labels.joinToString(", ")
    is SmartCondition.MediaType -> stringResource(
        if (isVideo) Res.string.smart_album_media_type_videos else Res.string.smart_album_media_type_photos
    )
}

@Composable
private fun SmartPreviewSection(
    count: Int?,
    sampleIds: List<String>,
    isPreviewing: Boolean,
    hasConditions: Boolean,
    baseUrl: String,
) {
    if (!hasConditions) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    count != null -> stringResource(Res.string.smart_album_preview_count, count)
                    else -> stringResource(Res.string.smart_album_preview_calculating)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (isPreviewing) {
                Spacer(Modifier.width(10.dp))
                CircularProgressIndicator(modifier = Modifier.size(IconSize.sm), strokeWidth = 2.dp)
            }
        }
        if (sampleIds.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sampleIds, key = { it }) { id ->
                    AsyncImage(
                        model = "$baseUrl/api/assets/$id/thumbnail?size=Small",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}

// ── Add-condition menu ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddConditionMenuSheet(onDismiss: () -> Unit, onPick: (EditorSheet) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = Spacing.xl)) {
            SheetHeader(
                stringResource(Res.string.smart_album_add_condition),
                modifier = Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.md),
            )
            SheetOptionRow(PhotonneIcons.Person, stringResource(Res.string.smart_album_cond_people), onClick = { onPick(EditorSheet.People) })
            SheetOptionRow(PhotonneIcons.Folder, stringResource(Res.string.smart_album_cond_folders), onClick = { onPick(EditorSheet.Folders) })
            SheetOptionRow(Icons.Outlined.DateRange, stringResource(Res.string.smart_album_cond_dates), onClick = { onPick(EditorSheet.Dates) })
            SheetOptionRow(Icons.Outlined.Image, stringResource(Res.string.smart_album_cond_scenes), onClick = { onPick(EditorSheet.Scenes) })
            SheetOptionRow(Icons.Outlined.Category, stringResource(Res.string.smart_album_cond_objects), onClick = { onPick(EditorSheet.Objects) })
            SheetOptionRow(PhotonneIcons.Videos, stringResource(Res.string.smart_album_cond_media_type), onClick = { onPick(EditorSheet.MediaType) })
        }
    }
}

// ── People select ────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeopleSelectSheet(
    results: PickerResults<PersonRef>,
    baseUrl: String,
    existing: SmartCondition.People?,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (SmartCondition.People) -> Unit,
) {
    var selected by remember { mutableStateOf(existing?.people?.map { it.id }?.toSet() ?: emptySet()) }
    var matchAll by remember { mutableStateOf(existing?.matchAll ?: false) }
    // Display data for the selected-chips header, independent of the current
    // search results (a selected person may not be in the visible top-N).
    val refs = remember { mutableStateMapOf<String, PersonRef>().apply { existing?.people?.forEach { put(it.id, it) } } }

    SearchSelectScaffold(
        title = stringResource(Res.string.smart_album_cond_people),
        onDismiss = onDismiss,
        onConfirm = { onConfirm(SmartCondition.People(people = selected.mapNotNull { refs[it] }, matchAll = matchAll)) },
        confirmEnabled = selected.isNotEmpty(),
        header = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilterChip(selected = !matchAll, onClick = { matchAll = false }, label = { Text(stringResource(Res.string.smart_album_match_any)) })
                FilterChip(selected = matchAll, onClick = { matchAll = true }, label = { Text(stringResource(Res.string.smart_album_match_all_together)) })
            }
            PickerSearchField(results.query, onQueryChange, stringResource(Res.string.smart_album_search_person))
            SelectedChipsHeader(
                items = selected.mapNotNull { id -> refs[id]?.let { id to it.name } },
                onRemove = { selected = selected - it },
            )
        },
        body = {
            PickerListBody(results, onRetry = { onQueryChange(results.query) }) {
                items(results.results, key = { it.id }) { person ->
                    val isSel = person.id in selected
                    PersonSelectRow(person, baseUrl, isSel) {
                        selected = if (isSel) selected - person.id else { refs[person.id] = person; selected + person.id }
                    }
                }
            }
        },
    )
}

// ── Folder select (expandable tree + search fallback) ────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderSelectSheet(
    roots: List<FolderNode>,
    all: List<FolderRef>,
    isLoading: Boolean,
    error: UiError?,
    onRetry: () -> Unit,
    existing: SmartCondition.Folders?,
    onDismiss: () -> Unit,
    onConfirm: (SmartCondition.Folders) -> Unit,
) {
    var selected by remember { mutableStateOf(existing?.folders?.map { it.id }?.toSet() ?: emptySet()) }
    var query by remember { mutableStateOf("") }
    // Everything starts collapsed — including the Personales / Compartidas groups.
    var expanded by remember(roots) { mutableStateOf(emptySet<String>()) }
    val refById = remember(all, existing) { (all + (existing?.folders ?: emptyList())).associateBy { it.id } }
    val selectedPaths = remember(selected, refById) { selected.mapNotNull { refById[it]?.path } }

    // A folder is "covered" when a strict ancestor is already selected: the
    // backend pulls its whole subtree in, so it's shown checked + locked.
    fun covered(path: String): Boolean = selectedPaths.any { p -> path != p && path.startsWith("$p/") }
    // Selecting a folder drops any already-selected descendants (the parent
    // now covers them) so the chip set and the wire rule stay minimal.
    fun toggle(id: String, path: String) {
        selected = if (id in selected) selected - id
        else (selected.filterNot { refById[it]?.path?.startsWith("$path/") == true } + id).toSet()
    }

    val q = query.trim().lowercase()
    val searching = q.isNotEmpty()
    val (personalRoots, sharedRoots) = roots.partition { !it.isShared }
    // Search stays in tree view: prune to branches that contain a match, keeping
    // the ancestors so you see WHERE the match lives; then force everything open.
    val personalNodes = if (searching) filterFolderTree(personalRoots, q) else personalRoots
    val sharedNodes = if (searching) filterFolderTree(sharedRoots, q) else sharedRoots
    val effExpanded = if (searching) collectFolderIds(personalNodes) + collectFolderIds(sharedNodes) else expanded

    // Multi-select: a checkbox in the trailing slot. A covered (locked) row still
    // shows a tick but is disabled.
    val trailing: @Composable (Boolean, Boolean, () -> Unit) -> Unit = { checked, enabled, onToggle ->
        Checkbox(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
    }

    val personalLabel = stringResource(Res.string.folders_scope_personal)
    val sharedLabel = stringResource(Res.string.folders_scope_shared)

    SearchSelectScaffold(
        title = stringResource(Res.string.smart_album_cond_folders),
        onDismiss = onDismiss,
        onConfirm = {
            // copy() keeps includeSubfolders from a rule made elsewhere (web).
            val picked = selected.mapNotNull { refById[it] }
            onConfirm(existing?.copy(folders = picked) ?: SmartCondition.Folders(picked))
        },
        confirmEnabled = selected.isNotEmpty(),
        header = {
            PickerSearchField(query, { query = it }, stringResource(Res.string.smart_album_search_folder))
            Text(
                stringResource(Res.string.smart_album_folders_include_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectedChipsHeader(
                items = selected.mapNotNull { id -> refById[id]?.let { id to it.name } },
                onRemove = { selected = selected - it },
            )
        },
        body = {
            when {
                isLoading && all.isEmpty() ->
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null && all.isEmpty() ->
                    PickerError(error, onRetry)
                personalNodes.isEmpty() && sharedNodes.isEmpty() ->
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            if (searching) stringResource(Res.string.search_no_results) else stringResource(Res.string.smart_album_folders_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                else -> LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    folderGroup(
                        groupId = "grp:personal", label = personalLabel, nodes = personalNodes,
                        searching = searching, userExpanded = expanded, effExpanded = effExpanded,
                        onToggleGroup = { expanded = expanded.toggleMember("grp:personal") },
                        onToggleExpand = { id -> expanded = expanded.toggleMember(id) },
                        isSelected = { it.id in selected }, isCovered = { covered(it.path) },
                        onToggleSelect = { toggle(it.id, it.path) },
                        trailing = trailing,
                    )
                    folderGroup(
                        groupId = "grp:shared", label = sharedLabel, nodes = sharedNodes,
                        searching = searching, userExpanded = expanded, effExpanded = effExpanded,
                        onToggleGroup = { expanded = expanded.toggleMember("grp:shared") },
                        onToggleExpand = { id -> expanded = expanded.toggleMember(id) },
                        isSelected = { it.id in selected }, isCovered = { covered(it.path) },
                        onToggleSelect = { toggle(it.id, it.path) },
                        trailing = trailing,
                    )
                }
            }
        },
    )
}

// ── Label select (scenes / objects) ──────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabelSelectSheet(
    title: String,
    placeholder: String,
    results: PickerResults<LabelRef>,
    baseUrl: String,
    existingLabels: List<String>,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit,
) {
    var picked by remember { mutableStateOf(existingLabels.toSet()) }

    SearchSelectScaffold(
        title = title,
        onDismiss = onDismiss,
        onConfirm = { onConfirm(picked.toList()) },
        confirmEnabled = picked.isNotEmpty(),
        header = {
            PickerSearchField(results.query, onQueryChange, placeholder)
            SelectedChipsHeader(items = picked.map { it to it }, onRemove = { picked = picked - it })
        },
        body = {
            PickerListBody(results, onRetry = { onQueryChange(results.query) }) {
                items(results.results, key = { it.label }) { label ->
                    val isSel = label.label in picked
                    LabelRow(label, baseUrl, isSel) {
                        picked = if (isSel) picked - label.label else picked + label.label
                    }
                }
            }
        },
    )
}

// ── Searchable picker building blocks ─────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSelectScaffold(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean,
    header: @Composable ColumnScope.() -> Unit,
    body: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SheetHeader(title)
            header()
            body()
            SheetActions {
                CompactSecondaryButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = onDismiss,
                )
                CompactPrimaryButton(
                    label = stringResource(Res.string.action_apply),
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                )
            }
        }
    }
}

/** Loading / error / empty / list body that fills the remaining sheet height. */
@Composable
private fun ColumnScope.PickerListBody(
    results: PickerResults<*>,
    onRetry: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val isEmpty = results.results.isEmpty()
    when {
        results.isLoading && isEmpty ->
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        // Before "no results": a failed load says why, not that there are none.
        results.error != null && !results.isLoading ->
            PickerError(results.error, onRetry)
        results.loadedOnce && isEmpty ->
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.search_no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        else -> LazyColumn(Modifier.fillMaxWidth().weight(1f)) { content() }
    }
}

/** A picker's failed load: the cause with Reintentar, filling the body. */
@Composable
private fun ColumnScope.PickerError(error: UiError, onRetry: () -> Unit) {
    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
        ErrorBanner(error = error, onRetry = onRetry)
    }
}

@Composable
private fun PickerSearchField(query: String, onQueryChange: (String) -> Unit, placeholder: String) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(PhotonneIcons.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) { Icon(PhotonneIcons.Close, contentDescription = stringResource(Res.string.action_clear)) }
            }
        },
        singleLine = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SelectedChipsHeader(items: List<Pair<String, String>>, onRemove: (String) -> Unit) {
    if (items.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        items.forEach { (id, text) ->
            InputChip(
                selected = true,
                onClick = { onRemove(id) },
                label = { Text(text) },
                trailingIcon = { Icon(PhotonneIcons.Close, contentDescription = stringResource(Res.string.action_remove), modifier = Modifier.size(IconSize.sm)) },
            )
        }
    }
}

@Composable
private fun PersonSelectRow(person: PersonRef, baseUrl: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = { onToggle() }, role = Role.Checkbox)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            person.coverFaceId?.let {
                AsyncImage(
                    model = "$baseUrl/api/faces/$it/thumbnail",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(Spacing.md))
        Text(person.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Checkbox(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun LabelRow(label: LabelRef, baseUrl: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = { onToggle() }, role = Role.Checkbox)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant)) {
            label.coverAssetId?.let {
                AsyncImage(
                    model = "$baseUrl/api/assets/$it/thumbnail?size=Small",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(Spacing.md))
        Text(label.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Checkbox(checked = checked, onCheckedChange = null)
    }
}

// ── Date range ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeSheet(
    existing: SmartCondition.DateRange?,
    onDismiss: () -> Unit,
    onConfirm: (SmartCondition.DateRange) -> Unit,
) {
    var from by remember { mutableStateOf(existing?.from) }
    var to by remember { mutableStateOf(existing?.to) }
    var picking by remember { mutableStateOf<Boolean?>(null) } // true = from, false = to
    // Dos formas de acotar: entre dos fechas fijas, o "de los últimos N días,
    // meses o años", que rueda sola (el servidor rematerializa el álbum).
    var rolling by remember { mutableStateOf(existing?.window != null) }
    var amountText by remember { mutableStateOf((existing?.window?.amount ?: 30).toString()) }
    var period by remember { mutableStateOf(existing?.window?.period ?: RollingWindow.Period.Days) }
    val amount = amountText.toIntOrNull()?.takeIf { it in 1..RollingWindow.MAX_AMOUNT }

    SelectSheetScaffold(
        title = stringResource(Res.string.smart_album_cond_dates),
        isLoading = false,
        isEmpty = false,
        emptyText = "",
        onDismiss = onDismiss,
        onConfirm = {
            onConfirm(
                if (rolling && amount != null) {
                    SmartCondition.DateRange(from = null, to = null, window = RollingWindow(amount, period))
                } else {
                    SmartCondition.DateRange(from, to)
                }
            )
        },
        confirmEnabled = if (rolling) amount != null else from != null || to != null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SegmentedChoiceRow(
                options = listOf(
                    SegmentOption(false, stringResource(Res.string.smart_album_date_mode_between)),
                    SegmentOption(true, stringResource(Res.string.smart_album_date_mode_last))
                ),
                selected = rolling,
                onSelect = { rolling = it }
            )
            if (rolling) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { text -> amountText = text.filter { it.isDigit() }.take(4) },
                    label = { Text(stringResource(Res.string.smart_album_window_amount)) },
                    singleLine = true,
                    isError = amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(
                        RollingWindow.Period.Days to Res.string.smart_album_window_days,
                        RollingWindow.Period.Months to Res.string.smart_album_window_months,
                        RollingWindow.Period.Years to Res.string.smart_album_window_years
                    ).forEach { (option, label) ->
                        FilterChip(
                            selected = period == option,
                            onClick = { period = option },
                            label = { Text(stringResource(label)) }
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.smart_album_window_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    PickerField(
                        label = stringResource(Res.string.smart_album_date_from),
                        value = from,
                        icon = PhotonneIcons.Calendar,
                        onClick = { picking = true },
                        modifier = Modifier.weight(1f)
                    )
                    PickerField(
                        label = stringResource(Res.string.smart_album_date_to),
                        value = to,
                        icon = PhotonneIcons.Calendar,
                        onClick = { picking = false },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    picking?.let { isFrom ->
        DatePickerSheet(
            initialIso = if (isFrom) from else to,
            onPick = { iso ->
                if (isFrom) from = iso else to = iso
                picking = null
            },
        )
    }
}

// ── Media type ───────────────────────────────────────────────────────────────

@Composable
private fun MediaTypeSheet(
    existing: SmartCondition.MediaType?,
    onDismiss: () -> Unit,
    onConfirm: (SmartCondition.MediaType) -> Unit,
) {
    // Vídeos por defecto: es lo que más cuesta encontrar a mano.
    var mediaType by remember { mutableStateOf(existing?.mediaType ?: SmartCondition.MediaType.VIDEO) }

    SelectSheetScaffold(
        title = stringResource(Res.string.smart_album_cond_media_type),
        isLoading = false,
        isEmpty = false,
        emptyText = "",
        onDismiss = onDismiss,
        onConfirm = { onConfirm(SmartCondition.MediaType(mediaType)) },
        confirmEnabled = true,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FilterChip(
                selected = mediaType == SmartCondition.MediaType.VIDEO,
                onClick = { mediaType = SmartCondition.MediaType.VIDEO },
                label = { Text(stringResource(Res.string.smart_album_media_type_videos)) },
            )
            FilterChip(
                selected = mediaType == SmartCondition.MediaType.IMAGE,
                onClick = { mediaType = SmartCondition.MediaType.IMAGE },
                label = { Text(stringResource(Res.string.smart_album_media_type_photos)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerSheet(initialIso: String?, onPick: (String?) -> Unit) {
    val initialMillis = initialIso?.let {
        runCatching {
            val date = kotlinx.datetime.LocalDate.parse(it)
            date.toEpochDays().toLong() * 86_400_000L
        }.getOrNull()
    }
    val pickerState = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = { onPick(initialIso) },
        confirmButton = {
            CompactPrimaryButton(
                label = stringResource(Res.string.action_accept),
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    val iso = millis?.let {
                        kotlin.time.Instant.fromEpochMilliseconds(it)
                            .toLocalDateTime(kotlinx.datetime.TimeZone.UTC).date.toString()
                    }
                    onPick(iso)
                }
            )
        },
        dismissButton = {
            CompactSecondaryButton(
                label = stringResource(Res.string.action_cancel),
                onClick = { onPick(initialIso) }
            )
        },
    ) {
        androidx.compose.material3.DatePicker(state = pickerState)
    }
}

// ── Shared sheet scaffold ────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectSheetScaffold(
    title: String,
    isLoading: Boolean,
    isEmpty: Boolean,
    emptyText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SheetHeader(title)
            when {
                isLoading -> Box(Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                isEmpty -> Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> content()
            }
            SheetActions {
                CompactSecondaryButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = onDismiss,
                )
                CompactPrimaryButton(
                    label = stringResource(Res.string.action_apply),
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                )
            }
        }
    }
}
