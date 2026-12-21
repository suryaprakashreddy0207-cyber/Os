package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.agent.AgentIntentExecutor
import com.example.agent.MyGenAspectRatio
import com.example.agent.MyGenImageSize
import com.example.data.ActionType
import com.example.data.StudioRecord
import com.example.data.StudioTool
import com.example.data.UiState
import com.example.ui.components.ActionLaunchBadge
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarAmber
import com.example.viewmodel.ImageStudioState
import com.example.viewmodel.StreamToolState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudioScreen(
    imageState: ImageStudioState,
    mediaState: StreamToolState,
    audioState: StreamToolState,
    mapsState: StreamToolState,
    recordsState: UiState<List<StudioRecord>>,
    onGenerateImage: (String, MyGenAspectRatio, MyGenImageSize, Bitmap?) -> Unit,
    onAnalyzeImage: (Bitmap, String) -> Unit,
    onAnalyzeVideo: (ByteArray, String, String) -> Unit,
    onTranscribeAudio: (ByteArray, String) -> Unit,
    onSearchPlaces: (String) -> Unit,
    onSpeakText: (String) -> Unit,
) {
    var activeToolIdx by remember { mutableIntStateOf(0) }
    val tools = listOf("Image", "Vision & Video", "Audio & TTS", "Maps")

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLaptop = maxWidth >= 900.dp

        if (isWideLaptop) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1240.dp)
                    .padding(horizontal = 20.dp),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(0.62f).fillMaxHeight(),
                ) {
                    item {
                        StudioBannerHeader()
                    }
                    item {
                        StudioToolSelectorRow(
                            tools = tools,
                            activeToolIdx = activeToolIdx,
                            onSelect = { activeToolIdx = it },
                        )
                    }
                    item {
                        when (activeToolIdx) {
                            0 -> ImageToolCard(imageState = imageState, onGenerate = onGenerateImage)
                            1 -> VisionVideoToolCard(mediaState = mediaState, onAnalyzeImage = onAnalyzeImage, onAnalyzeVideo = onAnalyzeVideo)
                            2 -> AudioTtsToolCard(audioState = audioState, onTranscribe = onTranscribeAudio, onSpeak = onSpeakText)
                            3 -> MapsToolCard(mapsState = mapsState, onSearch = onSearchPlaces)
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(0.38f).fillMaxHeight(),
                ) {
                    item {
                        Text(
                            "Recent Studio History",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCyan,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    when (recordsState) {
                        is UiState.Success -> {
                            if (recordsState.data.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = ObsidianContainer,
                                        border = BorderStroke(1.dp, ObsidianOutline),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            "Generated images, vision insights, transcriptions, and maps queries appear here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(14.dp),
                                        )
                                    }
                                }
                            } else {
                                items(recordsState.data.take(16), key = { it.id }) { rec ->
                                    StudioHistoryCard(rec)
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().widthIn(max = 820.dp),
            ) {
                item { StudioBannerHeader() }
                item {
                    StudioToolSelectorRow(
                        tools = tools,
                        activeToolIdx = activeToolIdx,
                        onSelect = { activeToolIdx = it },
                    )
                }
                item {
                    when (activeToolIdx) {
                        0 -> ImageToolCard(imageState = imageState, onGenerate = onGenerateImage)
                        1 -> VisionVideoToolCard(mediaState = mediaState, onAnalyzeImage = onAnalyzeImage, onAnalyzeVideo = onAnalyzeVideo)
                        2 -> AudioTtsToolCard(audioState = audioState, onTranscribe = onTranscribeAudio, onSpeak = onSpeakText)
                        3 -> MapsToolCard(mapsState = mapsState, onSearch = onSearchPlaces)
                    }
                }

                when (recordsState) {
                    is UiState.Success -> {
                        if (recordsState.data.isNotEmpty()) {
                            item {
                                Text(
                                    "Recent Studio History",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                            items(recordsState.data.take(12), key = { it.id }) { rec ->
                                StudioHistoryCard(rec)
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun StudioBannerHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(20.dp)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_banner),
            contentDescription = "MyGen Multimodal Studio",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ObsidianVoid.copy(alpha = 0.9f), ObsidianVoid.copy(alpha = 0.25f))
                    )
                )
                .padding(18.dp),
        ) {
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Text("STUDIO", style = MaterialTheme.typography.labelSmall, color = IrisViolet)
                Spacer(Modifier.height(4.dp))
                Text("Multimodal Lab", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Create, analyze, transcribe & explore", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StudioToolSelectorRow(
    tools: List<String>,
    activeToolIdx: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tools.forEachIndexed { idx, label ->
            val selected = activeToolIdx == idx
            Surface(
                onClick = { onSelect(idx) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) IrisViolet.copy(alpha = 0.18f) else ObsidianContainer,
                border = BorderStroke(1.dp, if (selected) IrisViolet else ObsidianOutline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pointerHoverIcon(PointerIcon.Hand)
                    .testTag("studio_tool_$idx"),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) IrisViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun StudioHistoryCard(rec: StudioRecord) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianContainer,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(StudioTool.fromRaw(rec.tool).label, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                val meta = listOfNotNull(rec.aspectRatio, rec.resolution).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                }
            }
            Text(rec.prompt, style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(rec.resultSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
        }
    }
}

@Composable
private fun ImageToolCard(
    imageState: ImageStudioState,
    onGenerate: (String, MyGenAspectRatio, MyGenImageSize, Bitmap?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var ratio by remember { mutableStateOf(MyGenAspectRatio.RATIO_16_9) }
    var size by remember { mutableStateOf(MyGenImageSize.SIZE_1K) }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                referenceBitmap = loadScaledBitmap(context, uri)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianContainer,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = IrisViolet, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate & Edit Images", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe your image or edit instruction...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("studio_image_prompt_input"),
            )

            Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MyGenAspectRatio.entries.forEach { item ->
                    val selected = item == ratio
                    Surface(
                        onClick = { ratio = item },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) NeonCyan.copy(alpha = 0.16f) else ObsidianVoid,
                        border = BorderStroke(1.dp, if (selected) NeonCyan else ObsidianOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            Text("Resolution", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MyGenImageSize.entries.forEach { item ->
                    val selected = item == size
                    Surface(
                        onClick = { size = item },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) SolarAmber.copy(alpha = 0.16f) else ObsidianVoid,
                        border = BorderStroke(1.dp, if (selected) SolarAmber else ObsidianOutline),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp),
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (referenceBitmap != null) "Ref Ready" else "Ref Photo")
                }
                Button(
                    onClick = { onGenerate(prompt, ratio, size, referenceBitmap) },
                    enabled = prompt.isNotBlank() && imageState !is ImageStudioState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("generate_image_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate")
                }
            }

            if (referenceBitmap != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        bitmap = referenceBitmap!!.asImageBitmap(),
                        contentDescription = "Reference photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Text("Editing from attached reference image", style = MaterialTheme.typography.bodySmall, color = EmeraldPulse, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { referenceBitmap = null }) { Text("Clear") }
                }
            }

            when (imageState) {
                is ImageStudioState.Loading -> Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)).background(ObsidianVoid),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = NeonCyan)
                        Spacer(Modifier.height(10.dp))
                        Text("Synthesizing image (may take 30–60s)...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                is ImageStudioState.Success -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = imageState.bitmap.asImageBitmap(),
                        contentDescription = imageState.prompt,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianVoid),
                    )
                    OutlinedButton(
                        onClick = { AgentIntentExecutor.shareBitmap(context, imageState.bitmap, imageState.prompt) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share Creation")
                    }
                }
                is ImageStudioState.Error -> Text(imageState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                is ImageStudioState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun VisionVideoToolCard(
    mediaState: StreamToolState,
    onAnalyzeImage: (Bitmap, String) -> Unit,
    onAnalyzeVideo: (ByteArray, String, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = loadScaledBitmap(context, uri)
                pickedBitmap = bmp
                if (bmp != null) {
                    statusText = "Photo loaded — ready to analyze"
                }
            }
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                statusText = "Reading video clip..."
                val bytes = readUriBytes(context, uri)
                val mime = context.contentResolver.getType(uri) ?: "video/mp4"
                if (bytes != null) {
                    statusText = "Analyzing video (${bytes.size / 1024} KB)..."
                    onAnalyzeVideo(bytes, mime, question)
                } else {
                    statusText = "Could not read video file."
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianContainer,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Analyze Photos & Videos", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("What should MyGen inspect or summarize?") },
                modifier = Modifier.fillMaxWidth().testTag("vision_prompt_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Photo")
                }
                OutlinedButton(
                    onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Video")
                }
            }
            pickedBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Selected photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                )
                Button(
                    onClick = { onAnalyzeImage(bmp, question) },
                    enabled = mediaState !is StreamToolState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyze_photo_button"),
                ) {
                    Text("Analyze Photo")
                }
            }
            statusText?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = EmeraldPulse) }
            StreamResultBox(mediaState)
        }
    }
}

@Composable
private fun AudioTtsToolCard(
    audioState: StreamToolState,
    onTranscribe: (ByteArray, String) -> Unit,
    onSpeak: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var narratorText by remember { mutableStateOf("") }
    var fileNote by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val bytes = readUriBytes(context, uri)
                val mime = context.contentResolver.getType(uri) ?: "audio/mp3"
                if (bytes != null) {
                    fileNote = "Transcribing ${bytes.size / 1024} KB audio..."
                    onTranscribe(bytes, mime)
                } else {
                    fileNote = "Could not open audio file."
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianContainer,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Transcribe Audio File", style = MaterialTheme.typography.titleMedium)
                }
                Text("Select a voice memo, meeting recording, or audio clip (under 20 MB) for instant Gemini transcription & action items.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pick_audio_button"),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Choose Audio & Transcribe")
                }
                fileNote?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NeonCyan) }
                StreamResultBox(audioState)
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianContainer,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Text-to-Speech Narrator", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(
                    value = narratorText,
                    onValueChange = { narratorText = it },
                    label = { Text("Enter text for MyGen to speak aloud...") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("tts_input"),
                )
                Button(
                    onClick = { onSpeak(narratorText) },
                    enabled = narratorText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("tts_speak_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Speak Aloud")
                }
            }
        }
    }
}

@Composable
private fun MapsToolCard(
    mapsState: StreamToolState,
    onSearch: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianContainer,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Map, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Places & Maps Agent", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("e.g. Best late-night ramen near Downtown Seattle") },
                modifier = Modifier.fillMaxWidth().testTag("maps_query_input"),
            )
            Button(
                onClick = { onSearch(query) },
                enabled = query.isNotBlank() && mapsState !is StreamToolState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("maps_search_button"),
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Find Places")
            }
            StreamResultBox(mapsState)
            if (mapsState is StreamToolState.Success && !mapsState.mapsQuery.isNullOrBlank()) {
                ActionLaunchBadge(
                    label = "Open in Google Maps",
                    onClick = {
                        AgentIntentExecutor.execute(context, ActionType.NAVIGATE_MAPS, mapsState.mapsQuery)
                    },
                )
            }
        }
    }
}

@Composable
private fun StreamResultBox(state: StreamToolState) {
    when (state) {
        is StreamToolState.Idle -> Unit
        is StreamToolState.Loading -> Box(Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        is StreamToolState.Streaming -> Surface(shape = RoundedCornerShape(12.dp), color = ObsidianVoid, border = BorderStroke(1.dp, ObsidianOutline)) {
            Text(state.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
        }
        is StreamToolState.Success -> Surface(shape = RoundedCornerShape(12.dp), color = ObsidianVoid, border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.5f))) {
            Text(state.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
        }
        is StreamToolState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

private suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val raw = BitmapFactory.decodeStream(stream) ?: return@use null
            val maxDim = 1280
            val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat())
            if (scale < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
            } else raw
        }
    }.getOrNull()
}

private suspend fun readUriBytes(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull()
}
