package com.music.bitchord.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.AutoEqParser
import com.music.bitchord.playback.TenBandEq
import com.music.bitchord.playback.TenBandEqProfile
import java.util.Locale

/**
 * ISO 10-band equalizer (31 Hz – 16 kHz), Bass Boost, Loudness contour,
 * AutoEQ headphone profile importer, and per-device EQ memory.
 *
 * Projects live into Klyra's existing SVF DSP cascade so audio glides smoothly
 * with zero clicks or dropouts.
 */
@Composable
internal fun TenBandAutoEqPanel(
    enabled: Boolean,
    currentRouteKey: String,
    legacyBands: List<Float>,
    onApplyLegacyBands: (List<Float>) -> Unit,
) {
    var profile by remember(currentRouteKey) {
        val saved = TenBandEqProfile.deserialize(AppSettings.eqProfileForRoute(currentRouteKey))
        mutableStateOf(
            saved ?: TenBandEqProfile(
                name = "Flat",
                bandsDb = TenBandEq.migrateFromSevenBand(legacyBands),
            ),
        )
    }
    var bands by remember(profile) { mutableStateOf(profile.bandsDb.copyOf()) }
    var bassBoost by remember(profile) { mutableFloatStateOf(profile.bassBoostDb) }
    var loudness by remember(profile) { mutableStateOf(profile.loudnessEnabled) }
    var showImport by remember { mutableStateOf(false) }
    var importName by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }

    fun pushToDsp(updated: TenBandEqProfile) {
        profile = updated
        AppSettings.saveEqProfileForRoute(currentRouteKey, updated.serialize())
        onApplyLegacyBands(updated.toLegacySevenBandCurve())
    }

    SettingsGroup(
        header = "10-Band ISO EQ & AutoEQ",
        footer = "Profile memory saved for \"$currentRouteKey\". Projects live into Klyra's gliding SVF engine.",
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Active profile: ${profile.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(
                    enabled = enabled,
                    onClick = {
                        val flat = TenBandEqProfile(name = "Flat")
                        bands = flat.bandsDb.copyOf()
                        bassBoost = 0f
                        loudness = false
                        pushToDsp(flat)
                        statusText = "Reset to Flat"
                    },
                ) {
                    Text("Flat")
                }
            }

            // 10 ISO band sliders (31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz)
            TenBandEq.BAND_LABELS.forEachIndexed { index, label ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(end = 2.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = bands[index],
                        onValueChange = { value ->
                            val next = bands.copyOf()
                            next[index] = value
                            bands = next
                        },
                        onValueChangeFinished = {
                            pushToDsp(
                                profile.copy(
                                    name = "Custom",
                                    bandsDb = bands.copyOf(),
                                    bassBoostDb = bassBoost,
                                    loudnessEnabled = loudness,
                                ),
                            )
                        },
                        valueRange = TenBandEq.MIN_GAIN_DB..TenBandEq.MAX_GAIN_DB,
                        enabled = enabled,
                        modifier = Modifier.weight(1f).height(28.dp),
                    )
                    Text(
                        text = String.format(Locale.US, "%+.1f", bands[index]),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Bass boost", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Slider(
                    value = bassBoost,
                    onValueChange = { bassBoost = it },
                    onValueChangeFinished = {
                        pushToDsp(profile.copy(bandsDb = bands.copyOf(), bassBoostDb = bassBoost, loudnessEnabled = loudness))
                    },
                    valueRange = 0f..9f,
                    enabled = enabled,
                    modifier = Modifier.weight(1f).height(28.dp),
                )
                Text(String.format(Locale.US, "+%.1f dB", bassBoost), fontSize = 11.sp)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Loudness contour", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(
                        "Subtle low & air boost for low-volume listening.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = loudness,
                    enabled = enabled,
                    onCheckedChange = { checked ->
                        loudness = checked
                        pushToDsp(profile.copy(bandsDb = bands.copyOf(), bassBoostDb = bassBoost, loudnessEnabled = checked))
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    enabled = enabled,
                    onClick = { showImport = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Import AutoEQ")
                }
                Button(
                    enabled = enabled,
                    onClick = {
                        pushToDsp(profile.copy(bandsDb = bands.copyOf(), bassBoostDb = bassBoost, loudnessEnabled = loudness))
                        statusText = "Saved for $currentRouteKey"
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save for device")
                }
            }
            statusText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false; importError = null },
            title = { Text("Import AutoEQ profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste GraphicEQ or ParametricEQ text from AutoEQ / squig.link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importName,
                        onValueChange = { importName = it },
                        label = { Text("Headphone / device name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it; importError = null },
                        label = { Text("AutoEQ data") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    importError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = AutoEqParser.parse(importText, importName.trim().ifEmpty { "AutoEQ" })
                        if (parsed == null) {
                            importError = "Could not parse GraphicEQ or ParametricEQ filters."
                        } else {
                            bands = parsed.bandsDb.copyOf()
                            bassBoost = 0f
                            loudness = false
                            pushToDsp(parsed)
                            statusText = "Imported ${parsed.name} (preamp ${String.format(Locale.US, "%.1f", parsed.preampDb)} dB)"
                            showImport = false
                            importText = ""
                            importError = null
                        }
                    },
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImport = false; importError = null }) { Text("Cancel") }
            },
        )
    }
}
