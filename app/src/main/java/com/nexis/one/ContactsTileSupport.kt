package com.nexis.one

import android.content.Context
import android.database.ContentObserver
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ContactTileEntry(val name: String, val photo: androidx.compose.ui.graphics.ImageBitmap?)

@Composable
fun rememberContactsTileEntries(context: Context, permissionGranted: Boolean, refreshKey: Int): List<ContactTileEntry> {
    val contacts = remember { mutableStateListOf<ContactTileEntry>() }
    val scope = rememberCoroutineScope()

    fun refreshContacts() {
        if (!permissionGranted) {
            contacts.clear()
            return
        }
        scope.launch {
            val latest = withContext(Dispatchers.IO) { loadContactTileEntries(context) }
            contacts.clear()
            contacts.addAll(latest)
        }
    }

    LaunchedEffect(permissionGranted, refreshKey) { refreshContacts() }

    DisposableEffect(permissionGranted) {
        if (!permissionGranted) {
            onDispose { }
        } else {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) { refreshContacts() }
            }
            context.contentResolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, observer)
            onDispose { context.contentResolver.unregisterContentObserver(observer) }
        }
    }
    return contacts
}

private fun loadContactTileEntries(context: Context): List<ContactTileEntry> {
    val namesAndPhotos = mutableListOf<Pair<String, String?>>()
    val projection = arrayOf(
        ContactsContract.Contacts._ID,
        ContactsContract.Contacts.DISPLAY_NAME,
        ContactsContract.Contacts.PHOTO_THUMBNAIL_URI
    )
    runCatching {
        context.contentResolver.query(ContactsContract.Contacts.CONTENT_URI, projection, null, null, null)?.use { cursor ->
            val nameColumn = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
            val photoColumn = cursor.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
            while (cursor.moveToNext()) {
                val name = if (nameColumn >= 0) cursor.getString(nameColumn).orEmpty() else ""
                if (name.isNotBlank()) {
                    val photo = if (photoColumn >= 0) cursor.getString(photoColumn) else null
                    namesAndPhotos += name to photo
                }
            }
        }
    }
    return namesAndPhotos.shuffled().take(9).map { (name, photoUri) ->
        val photo = photoUri?.let { uri ->
            runCatching {
                context.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use {
                    BitmapFactory.decodeStream(it)?.asImageBitmap()
                }
            }.getOrNull()
        }
        ContactTileEntry(name, photo)
    }
}

@Composable
fun ContactsTileFace(appLabel: String, contacts: List<ContactTileEntry>, compact: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(if (compact) 4.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            repeat(3) { rowIndex ->
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
                ) {
                    repeat(3) { columnIndex ->
                        val contact = contacts.getOrNull(rowIndex * 3 + columnIndex)
                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (contact?.photo != null) {
                                Image(
                                    bitmap = contact.photo,
                                    contentDescription = contact.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else if (contact != null) {
                                Text(
                                    text = contact.name.firstOrNull()?.uppercase() ?: "?",
                                    color = Color.White,
                                    fontSize = if (compact) 10.sp else 18.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = appLabel, color = Color.White, fontSize = if (compact) 8.sp else 11.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}
