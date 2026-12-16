package com.obinot.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.obinot.core.R
import com.obinot.app.data.NoteImage
import com.obinot.app.data.NoteImagesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Altura fija de la tarjeta para que el carrusel no cambie el layout al cargar. */
private val NOTE_IMAGE_CARD_HEIGHT = 336.dp
/** Alto del contenido del carrusel (sin el padding vertical de la sección). */
private val NOTE_IMAGES_SECTION_HEIGHT = 408.dp

/**
 * Sección opcional al final del resumen: busca imágenes relacionadas en
 * Wikipedia/Wikimedia y las muestra en un carrusel. Solo se compone cuando el
 * toggle de Settings está activo; nunca persiste nada en la nota.
 */
@Composable
fun NoteImagesSection(
    title: String,
    labels: List<String>,
    language: String,
    snackbarHostState: SnackbarHostState,
    summary: String = "",
    modifier: Modifier = Modifier
) {
    val initialCached = remember(title, labels, summary, language) {
        NoteImagesRepository.cached(title, labels, summary, language)
    }
    var images by remember(title, labels, summary, language) {
        mutableStateOf(initialCached.orEmpty())
    }
    var loading by remember(title, labels, summary, language) {
        mutableStateOf(
            initialCached == null && NoteImagesRepository.canSearch(title, labels, summary)
        )
    }

    LaunchedEffect(title, labels, summary, language) {
        val cached = NoteImagesRepository.cached(title, labels, summary, language)
        if (cached != null) {
            images = cached
            loading = false
            return@LaunchedEffect
        }
        if (!NoteImagesRepository.canSearch(title, labels, summary)) {
            images = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        // Debounce: el título/resumen se guardan mientras se escriben;
        // evitamos disparar requests por cada tecla.
        delay(600)
        images = NoteImagesRepository.fetch(title, labels, summary, language)
        loading = false
    }

    when {
        loading -> ShimmerBox(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .height(NOTE_IMAGES_SECTION_HEIGHT)
        )
        images.isNotEmpty() -> NoteImagesCarousel(
            images = images,
            snackbarHostState = snackbarHostState,
            modifier = modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NoteImagesCarousel(
    images: List<NoteImage>,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { images.size })
    var pendingDownload by remember { mutableStateOf<NoteImage?>(null) }

    val downloadLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/*")
    ) { uri ->
        val image = pendingDownload
        pendingDownload = null
        if (uri != null && image != null) {
            scope.launch {
                val bytes = NoteImagesRepository.download(image.fullUrl)
                val saved = if (bytes != null) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } != null
                    } catch (_: Exception) {
                        false
                    }
                } else {
                    false
                }
                snackbarHostState.showSnackbar(
                    context.getString(
                        if (saved) R.string.note_images_downloaded else R.string.note_images_download_failed
                    )
                )
            }
        }
    }

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.note_images_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(10.dp))

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val image = images[page]
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NOTE_IMAGE_CARD_HEIGHT)
            ) {
                Column {
                    AsyncImage(
                        // Coil 3: request-level crossfade was removed; transitions are
                        // configured on the ImageLoader (default here = no crossfade).
                        model = ImageRequest.Builder(context)
                            .data(image.thumbUrl)
                            .build(),
                        contentDescription = image.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    )
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = image.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val credit = listOf(image.author, image.license)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        if (credit.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = credit,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BouncyCapsule(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(image.pageUrl)))
                                    } catch (_: Exception) { }
                                },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Icon(
                                    Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.note_images_open),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            BouncyCapsule(
                                onClick = {
                                    pendingDownload = image
                                    val ext = if (image.fullUrl.endsWith(".png", true)) "png" else "jpg"
                                    downloadLauncher.launch("wikipedia_${page + 1}.$ext")
                                },
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.note_images_download),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            repeat(images.size) { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (selected) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        )
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(
                R.string.note_images_page_indicator,
                pagerState.currentPage + 1,
                images.size
            ) + " · " + stringResource(R.string.note_images_source),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
