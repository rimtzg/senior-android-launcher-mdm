package com.rimtzg.seniorlauncher.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.DevicePhoto
import com.rimtzg.seniorlauncher.DevicePhotosRepository
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Galería sencilla de alto contraste para ver las fotos del dispositivo en cuadrícula 2xN
 * y visor grande con botones ANTERIOR / SIGUIENTE.
 */
@Composable
fun PhotosScreen(
    photos: List<DevicePhoto>,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedIndex by remember { mutableIntStateOf(-1) }

    if (selectedIndex in photos.indices) {
        PhotoViewer(
            photos = photos,
            currentIndex = selectedIndex,
            onIndexChange = { selectedIndex = it },
            onAnnounce = onAnnounce,
            onBack = { selectedIndex = -1 }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp)
    ) {
        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.btn_back),
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_back),
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.photos_empty),
                    color = SeniorColors.HighContrastYellow,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(photos, key = { _, item -> item.id }) { index, photo ->
                    PhotoGridTile(
                        photo = photo,
                        onClick = { selectedIndex = index }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoGridTile(
    photo: DevicePhoto,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var thumb by remember(photo.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photo.id) {
        thumb = withContext(Dispatchers.IO) {
            DevicePhotosRepository.loadThumbnail(context, photo.uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(SeniorColors.CardDark)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        val loaded = thumb
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun PhotoViewer(
    photos: List<DevicePhoto>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val photo = photos[currentIndex]
    var fullBitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }
    var dragTotal by remember(photo.id) { mutableFloatStateOf(0f) }
    val prevLabel = stringResource(R.string.btn_prev_photo)
    val nextLabel = stringResource(R.string.btn_next_photo)
    val backLabel = stringResource(R.string.btn_back)

    LaunchedEffect(photo.id) {
        fullBitmap = null
        fullBitmap = withContext(Dispatchers.IO) {
            DevicePhotosRepository.loadFullBitmap(context, photo.uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    onAnnounce(backLabel)
                    onBack()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_back),
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .height(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SeniorColors.CardDark)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${currentIndex + 1} / ${photos.size}",
                    color = SeniorColors.HighContrastYellow,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SeniorColors.CardDark)
                .pointerInput(currentIndex, photos.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragTotal = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragTotal += dragAmount },
                        onDragEnd = {
                            if (dragTotal < -60f && currentIndex < photos.lastIndex) {
                                onAnnounce(nextLabel)
                                onIndexChange(currentIndex + 1)
                            } else if (dragTotal > 60f && currentIndex > 0) {
                                onAnnounce(prevLabel)
                                onIndexChange(currentIndex - 1)
                            }
                            dragTotal = 0f
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val loaded = fullBitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = photo.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (currentIndex > 0) {
                        onAnnounce(prevLabel)
                        onIndexChange(currentIndex - 1)
                    }
                },
                enabled = currentIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SeniorColors.FavoritesBlue,
                    disabledContainerColor = Color(0xFF1A2533)
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_prev_photo),
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_prev_photo),
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Button(
                onClick = {
                    if (currentIndex < photos.lastIndex) {
                        onAnnounce(nextLabel)
                        onIndexChange(currentIndex + 1)
                    }
                },
                enabled = currentIndex < photos.lastIndex,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SeniorColors.FavoritesBlue,
                    disabledContainerColor = Color(0xFF1A2533)
                )
            ) {
                Text(
                    text = stringResource(R.string.btn_next_photo),
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.btn_next_photo),
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
