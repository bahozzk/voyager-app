package com.bahoz.voyager.presentation.planner.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.R
import com.bahoz.voyager.domain.models.Trip

@Composable
fun SaveToTripDialog(
    trips: List<Trip>,
    onDismiss: () -> Unit,
    onSelectTrip: (Trip) -> Unit,
    onCreateNewTrip: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.details_save_to_trip),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (trips.isEmpty()) {
                    Text(
                        text = "You don't have any trips yet. Create a trip to save this journey.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Select a trip to save this journey:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                    ) {
                        LazyColumn {
                            items(
                                items = trips,
                                key = { it.id },
                                contentType = { "trip_option" }
                            ) { trip ->
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = trip.name,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    supportingContent = {
                                        val journeyCount = trip.journeys.size
                                        val countText = if (journeyCount == 1) {
                                            stringResource(R.string.summary_journeys_one, 1)
                                        } else {
                                            stringResource(R.string.summary_journeys_other, journeyCount)
                                        }
                                        Text(countText)
                                    },
                                    leadingContent = {
                                        Text(
                                            text = trip.emoji,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    },
                                    modifier = Modifier.clickable { onSelectTrip(trip) }
                                )
                                if (trip != trips.last()) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCreateNewTrip,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.dialog_create_new_trip))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}
