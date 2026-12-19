package com.kidgamer0022.supernova

import com.kidgamer0022.supernova.data.ProjectRepository
import com.kidgamer0022.supernova.data.SampleMarketplaceData
import com.kidgamer0022.supernova.data.SampleMusicLibrary
import com.kidgamer0022.supernova.data.SampleProjects
import com.kidgamer0022.supernova.engine.ColorGradingCompositor
import com.kidgamer0022.supernova.engine.KeyframeEvaluator
import com.kidgamer0022.supernova.engine.MaskCompositor
import com.kidgamer0022.supernova.model.AnimatableProperty
import com.kidgamer0022.supernova.model.ColorGradingSettings
import com.kidgamer0022.supernova.model.EasingType
import com.kidgamer0022.supernova.model.Keyframe
import com.kidgamer0022.supernova.model.KeyframeTrack
import com.kidgamer0022.supernova.model.LutPreset
import com.kidgamer0022.supernova.model.MaskConfig
import com.kidgamer0022.supernova.model.MaskKeyframe
import com.kidgamer0022.supernova.model.MaskShapeType
import com.kidgamer0022.supernova.model.MusicCategory
import com.kidgamer0022.supernova.model.ReviewItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kidgamer0022.supernova.data.local.AppDatabase
import com.kidgamer0022.supernova.data.local.ProjectEntity
import com.kidgamer0022.supernova.data.local.ProjectMappers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MotionCutTest {

    @Test
    fun testKeyframeInterpolation() {
        val track = KeyframeTrack(
            property = AnimatableProperty.SCALE,
            keyframes = listOf(
                Keyframe(timeMs = 0L, value = 1.0f, easing = EasingType.Linear),
                Keyframe(timeMs = 1000L, value = 2.0f, easing = EasingType.Linear)
            )
        )

        // At midpoint 500ms -> should be 1.5f
        val midVal = KeyframeEvaluator.interpolate(track, 500L, 1.0f)
        assertEquals(1.5f, midVal, 0.01f)

        // Before start -> clamp to first
        val beforeVal = KeyframeEvaluator.interpolate(track, -100L, 1.0f)
        assertEquals(1.0f, beforeVal, 0.01f)

        // After end -> clamp to last
        val afterVal = KeyframeEvaluator.interpolate(track, 1500L, 1.0f)
        assertEquals(2.0f, afterVal, 0.01f)
    }

    @Test
    fun testCubicBezierGraphEvaluation() {
        // Standard ease in-out
        val yMid = KeyframeEvaluator.solveCubicBezier(0.5f, 0.42f, 0.0f, 0.58f, 1.0f)
        assertEquals(0.5f, yMid, 0.05f)

        // Endpoint boundary checks
        val yZero = KeyframeEvaluator.solveCubicBezier(0f, 0.25f, 0.1f, 0.25f, 1f)
        assertEquals(0f, yZero, 0.01f)

        val yOne = KeyframeEvaluator.solveCubicBezier(1f, 0.25f, 0.1f, 0.25f, 1f)
        assertEquals(1f, yOne, 0.01f)
    }

    @Test
    fun testColorGradingMatrixAndScopes() {
        val settings = ColorGradingSettings(
            lutPreset = LutPreset.CYBER_NEON,
            exposure = 0.5f,
            contrast = 1.2f,
            temperature = -20f
        )

        val matrix = ColorGradingCompositor.createColorMatrix(settings)
        assertNotNull(matrix)

        val scopes = ColorGradingCompositor.computeScopeSamples(settings, 64)
        assertEquals(64, scopes.lumaWaveform.size)
        assertEquals(64, scopes.rParade.size)
        assertEquals(64, scopes.gParade.size)
        assertEquals(64, scopes.bParade.size)

        // Values should be normalized between 0 and 1
        assertTrue(scopes.lumaWaveform.all { it in 0.0f..1.0f })
    }

    @Test
    fun testMaskEvaluationAndAnimation() {
        val animatedMask = MaskConfig(
            id = "mask_test",
            shapeType = MaskShapeType.RECTANGLE,
            featherPx = 10f,
            isAnimated = true,
            keyframes = listOf(
                MaskKeyframe(timeMs = 0L, positionX = 0f, positionY = 0f, scale = 1.0f, rotation = 0f, featherPx = 0f),
                MaskKeyframe(timeMs = 1000L, positionX = 100f, positionY = 50f, scale = 2.0f, rotation = 90f, featherPx = 20f)
            )
        )

        val evalMid = MaskCompositor.evaluateMask(animatedMask, currentTimeMs = 500L, clipStartTimeMs = 0L, clipWidth = 400f, clipHeight = 800f)
        assertEquals(50f, evalMid.positionX, 0.1f)
        assertEquals(25f, evalMid.positionY, 0.1f)
        assertEquals(1.5f, evalMid.scaleX, 0.01f)
        assertEquals(45f, evalMid.rotation, 0.1f)
        assertEquals(10f, evalMid.featherPx, 0.1f)
        assertNotNull(evalMid.path)
        assertFalse(evalMid.isInverted)
    }

    @Test
    fun testMarketplaceReviewSystem() {
        val repo = ProjectRepository()
        val items = repo.marketplaceItems.value
        assertTrue(items.isNotEmpty())

        val firstItem = items.first()
        val initialReviewCount = firstItem.reviews.size

        val newReview = ReviewItem(
            userName = "Pro Director",
            userHandle = "@director_x",
            rating = 5,
            comment = "Astonishing preset quality and smooth transitions!"
        )
        repo.addReviewToMarketplaceItem(firstItem.id, newReview)

        val updated = repo.marketplaceItems.value.find { it.id == firstItem.id }
        assertNotNull(updated)
        assertEquals(initialReviewCount + 1, updated!!.reviews.size)
        assertEquals("Pro Director", updated.reviews.first().userName)
    }

    @Test
    fun testMusicLibraryCategoriesAndImport() {
        val tracks = SampleMusicLibrary.getAllTracks()
        assertTrue(tracks.any { it.category == MusicCategory.UPBEAT })
        assertTrue(tracks.any { it.category == MusicCategory.CINEMATIC })
        assertTrue(tracks.any { it.category == MusicCategory.AMBIENT })
        assertTrue(tracks.any { it.category == MusicCategory.ELECTRONIC })

        val upbeatTrack = tracks.first { it.category == MusicCategory.UPBEAT }
        assertTrue(upbeatTrack.bpm > 100)
        assertTrue(upbeatTrack.waveformSamples.isNotEmpty())

        // Test project audio track import
        val repo = ProjectRepository(seedSampleProjects = true)
        repo.importMusicTrackToProject(upbeatTrack, 1000L)

        val proj = repo.currentProject.value
        val hasImportedTrack = proj.tracks.any { track ->
            track.clips.any { it.title.contains(upbeatTrack.title) }
        }
        assertTrue(hasImportedTrack)
    }

    @Test
    fun testAiVideoCaptionsImportToProject() {
        val repo = ProjectRepository(seedSampleProjects = true)
        val sampleCaptions = listOf(
            com.kidgamer0022.supernova.engine.AiCaptionItem(
                text = "VIRAL CUT",
                startOffsetMs = 0L,
                durationMs = 1500L,
                colorHex = 0xFF00E5FF,
                isEmphasis = true
            ),
            com.kidgamer0022.supernova.engine.AiCaptionItem(
                text = "NEXT LEVEL SPEED",
                startOffsetMs = 1800L,
                durationMs = 1600L,
                colorHex = 0xFFFFFFFF,
                isEmphasis = false
            )
        )

        repo.addCaptionsToProject(sampleCaptions, baseTimeMs = 500L)

        val proj = repo.currentProject.value
        val textTrack = proj.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.TEXT_STICKER }
        assertNotNull(textTrack)
        assertTrue(textTrack!!.clips.any { it.title == "VIRAL CUT" && it.textConfig?.isBold == true })
        assertTrue(textTrack.clips.any { it.title == "NEXT LEVEL SPEED" })
    }

    @Test
    fun testAiCutoutMaskStructure() {
        val mask = MaskConfig(
            name = "AI Cutout (Dancer)",
            shapeType = MaskShapeType.FREEFORM_POLYGON,
            featherPx = 14f,
            vertices = listOf(
                com.kidgamer0022.supernova.model.MaskVertex(x = -100f, y = -120f),
                com.kidgamer0022.supernova.model.MaskVertex(x = 100f, y = -120f),
                com.kidgamer0022.supernova.model.MaskVertex(x = 120f, y = 100f),
                com.kidgamer0022.supernova.model.MaskVertex(x = 0f, y = 160f),
                com.kidgamer0022.supernova.model.MaskVertex(x = -120f, y = 100f)
            )
        )
        val cutoutResult = com.kidgamer0022.supernova.engine.AiCutoutResult(
            mask = mask,
            subjectLabel = "Dancer",
            auraColorHex = 0xFF00E5FF,
            confidence = 0.96f
        )

        assertEquals("Dancer", cutoutResult.subjectLabel)
        assertEquals(5, cutoutResult.mask.vertices.size)
        assertEquals(14f, cutoutResult.mask.featherPx, 0.01f)
        assertTrue(cutoutResult.confidence > 0.9f)
    }

    @Test
    fun testActionStackUndoAndRedo() {
        val stack = com.kidgamer0022.supernova.data.ActionStack(maxStackSize = 10)
        assertFalse(stack.canUndo.value)
        assertFalse(stack.canRedo.value)

        val projectA = SampleProjects.createCyberpunkProject()
        val projectB = projectA.copy(title = "Edited Title")
        val projectC = projectB.copy(title = "Final Title")

        // 1. Perform edit 1: A -> B
        stack.pushAction("Edit Title 1", projectA)
        assertTrue(stack.canUndo.value)
        assertFalse(stack.canRedo.value)
        assertEquals("Edit Title 1", stack.lastUndoDescription.value)

        // 2. Perform edit 2: B -> C
        stack.pushAction("Edit Title 2", projectB)
        assertEquals(2, stack.undoCount)
        assertEquals(0, stack.redoCount)

        // 3. Undo edit 2 -> restores projectB, pushes current projectC to redo
        val undoResult1 = stack.undo(projectC)
        assertNotNull(undoResult1)
        assertEquals("Edited Title", undoResult1!!.first.title)
        assertEquals("Edit Title 2", undoResult1.second)
        assertTrue(stack.canUndo.value)
        assertTrue(stack.canRedo.value)
        assertEquals("Edit Title 2", stack.lastRedoDescription.value)

        // 4. Undo edit 1 -> restores projectA
        val undoResult2 = stack.undo(undoResult1.first)
        assertNotNull(undoResult2)
        assertEquals(projectA.title, undoResult2!!.first.title)
        assertFalse(stack.canUndo.value)
        assertTrue(stack.canRedo.value)

        // 5. Redo edit 1 -> restores projectB
        val redoResult1 = stack.redo(undoResult2.first)
        assertNotNull(redoResult1)
        assertEquals("Edited Title", redoResult1!!.first.title)
        assertTrue(stack.canUndo.value)

        // 6. Redo edit 2 -> restores projectC
        val redoResult2 = stack.redo(redoResult1.first)
        assertNotNull(redoResult2)
        assertEquals("Final Title", redoResult2!!.first.title)
        assertFalse(stack.canRedo.value)
    }

    @Test
    fun testRepositoryGlobalUndoRedoOperations() {
        val repo = ProjectRepository(seedSampleProjects = true)
        assertFalse(repo.canUndo.value)

        val initialClipsCount = repo.currentProject.value.tracks.first().clips.size
        val targetClip = repo.currentProject.value.tracks.first().clips.first()

        // 1. Duplicate clip
        repo.duplicateClip(targetClip.id)
        val afterDupClipsCount = repo.currentProject.value.tracks.first().clips.size
        assertEquals(initialClipsCount + 1, afterDupClipsCount)
        assertTrue(repo.canUndo.value)

        // 2. Undo duplication
        val undoneDesc = repo.undo()
        assertEquals("Duplicate Clip", undoneDesc)
        assertEquals(initialClipsCount, repo.currentProject.value.tracks.first().clips.size)
        assertTrue(repo.canRedo.value)

        // 3. Redo duplication
        val redoneDesc = repo.redo()
        assertEquals("Duplicate Clip", redoneDesc)
        assertEquals(initialClipsCount + 1, repo.currentProject.value.tracks.first().clips.size)

        // 4. Delete clip
        repo.deleteClip(targetClip.id)
        assertFalse(repo.currentProject.value.tracks.first().clips.any { it.id == targetClip.id })

        // 5. Undo deletion
        val undoDeleteDesc = repo.undo()
        assertNotNull(undoDeleteDesc)
        assertTrue(repo.currentProject.value.tracks.first().clips.any { it.id == targetClip.id })
    }

    @Test
    fun testVoiceOverRecordingImport() {
        val repo = ProjectRepository(seedSampleProjects = true)
        val recordedVoiceOver = com.kidgamer0022.supernova.engine.RecordedVoiceOver(
            title = "Voiceover 1",
            durationMs = 4200L,
            waveformPoints = listOf(0.1f, 0.45f, 0.8f, 0.6f, 0.2f),
            fileUri = "file:///data/user/0/com.kidgamer0022.supernova/files/voiceovers/voiceover_test.wav"
        )

        repo.importVoiceOverToProject(recordedVoiceOver, playheadTimeMs = 2000L)

        val proj = repo.currentProject.value
        val audioTrack = proj.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.AUDIO }
        assertNotNull(audioTrack)

        val voClip = audioTrack!!.clips.find { it.title.contains("Voiceover 1") }
        assertNotNull(voClip)
        assertEquals(2000L, voClip!!.startTimeMs)
        assertEquals(4200L, voClip.durationMs)
        assertEquals(recordedVoiceOver.fileUri, voClip.mediaUri)
        assertEquals(5, voClip.waveformSamples.size)
        assertTrue(proj.durationMs >= 6200L)
        assertTrue(repo.canUndo.value)

        // Test undoing voice-over insertion
        val undoDesc = repo.undo()
        assertEquals("Record Voiceover 1", undoDesc)
        val audioTrackAfterUndo = repo.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.AUDIO }
        assertFalse(audioTrackAfterUndo?.clips?.any { it.title.contains("Voiceover 1") } == true)
    }

    @Test
    fun testRoomDatabaseDaoOperations() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.createInMemory(context)
        val dao = db.projectDao()

        assertEquals(0, dao.getProjectCount())

        // 1. Insert initial sample projects
        val sampleEntities = ProjectMappers.getInitialEntities()
        assertTrue(sampleEntities.isNotEmpty())
        dao.insertProjects(sampleEntities)

        assertEquals(sampleEntities.size, dao.getProjectCount())
        val fetchedList = dao.getAllProjects().first()
        assertEquals(sampleEntities.size, fetchedList.size)

        val firstProject = fetchedList.first()
        assertNotNull(firstProject.thumbnailResId)
        assertTrue(firstProject.durationMs > 0)
        assertTrue(firstProject.updatedAt > 0)

        // 2. Rename existing project in Room
        val renamedTitle = "Studio Timeline Cut"
        val newTimestamp = System.currentTimeMillis() + 1000L
        dao.renameProject(firstProject.id, renamedTitle, newTimestamp)

        val updatedProject = dao.getProjectById(firstProject.id)
        assertNotNull(updatedProject)
        assertEquals(renamedTitle, updatedProject!!.title)
        assertEquals(newTimestamp, updatedProject.updatedAt)

        // 3. Delete project from Room
        dao.deleteProjectById(firstProject.id)
        val afterDeleteCount = dao.getProjectCount()
        assertEquals(sampleEntities.size - 1, afterDeleteCount)
        val checkDeleted = dao.getProjectById(firstProject.id)
        assertTrue(checkDeleted == null)

        db.close()
    }

    @Test
    fun testProjectTimestampAndDurationFormatting() {
        val now = System.currentTimeMillis()

        val justNow = ProjectMappers.formatProjectTimestamp(now - 15_000L)
        assertEquals("Just now", justNow)

        val fiveMins = ProjectMappers.formatProjectTimestamp(now - 5 * 60_000L)
        assertEquals("5m ago", fiveMins)

        val threeHours = ProjectMappers.formatProjectTimestamp(now - 3 * 3600_000L)
        assertEquals("3h ago", threeHours)

        // Duration formatting
        val dur10s = ProjectMappers.formatDuration(10_000L)
        assertEquals("00:10", dur10s)

        val dur85s = ProjectMappers.formatDuration(85_000L)
        assertEquals("01:25", dur85s)
    }

    @Test
    fun testRepositoryWithRoomDaoIntegration() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.createInMemory(context)
        val dao = db.projectDao()
        val repo = ProjectRepository(dao)

        // Create a user-authored project (not auto-seeded sample IDs)
        val userProject = ProjectMappers.toEntity(
            com.kidgamer0022.supernova.model.Project(
                id = "user_proj_1",
                title = "My Real Edit",
                aspectRatio = com.kidgamer0022.supernova.model.AspectRatio.PORTRAIT_9_16
            )
        )
        dao.insertProjects(listOf(userProject))

        val projectsFlow = repo.savedProjectEntities.first()
        assertTrue(projectsFlow.isNotEmpty())

        val targetProj = projectsFlow.first()
        repo.renameProject(targetProj.id, "Renamed in Repo")

        // Allow async IO persistence to commit
        kotlinx.coroutines.delay(300L)

        val renamedInDao = dao.getProjectById(targetProj.id)
        assertEquals("Renamed in Repo", renamedInDao?.title)

        repo.deleteProject(targetProj.id)
        kotlinx.coroutines.delay(300L)

        val deletedFromDao = dao.getProjectById(targetProj.id)
        assertTrue(deletedFromDao == null)

        db.close()
    }

    @Test
    fun testEditorViewModelCreationViaFactory() {
        val factory = androidx.lifecycle.viewmodel.viewModelFactory {
            addInitializer(com.kidgamer0022.supernova.ui.EditorViewModel::class) {
                com.kidgamer0022.supernova.ui.EditorViewModel(repository = ProjectRepository())
            }
        }
        val vm = androidx.lifecycle.ViewModelProvider.create(
            store = androidx.lifecycle.ViewModelStore(),
            factory = factory
        )[com.kidgamer0022.supernova.ui.EditorViewModel::class.java]
        assertNotNull(vm)
    }

    @Test
    fun testBottomDockOperationsAndUndoRedo() {
        val repo = ProjectRepository(seedSampleProjects = true)
        val targetClip = repo.currentProject.value.tracks.first().clips.first()
        val origCount = repo.currentProject.value.tracks.first().clips.size

        // 1. Split into 3 equal parts + undo
        repo.splitClipIntoParts(targetClip.id, 3)
        val afterSplit = repo.currentProject.value.tracks.first().clips
        assertEquals(origCount + 2, afterSplit.size)
        assertTrue(afterSplit.any { it.title.contains("(1/3)") })
        assertTrue(afterSplit.any { it.title.contains("(3/3)") })
        assertEquals("Split into 3 Parts", repo.undo())
        assertEquals(origCount, repo.currentProject.value.tracks.first().clips.size)

        // 2. Link toggle
        assertFalse(repo.currentProject.value.findClip(targetClip.id)!!.isLocked)
        val linked = repo.toggleClipLink(targetClip.id)
        assertEquals(true, linked)
        assertTrue(repo.currentProject.value.findClip(targetClip.id)!!.isLocked)

        // 3. Layout aspect ratio + frame preset
        repo.updateProjectLayout(
            aspectRatio = com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9,
            clipId = targetClip.id,
            layoutPresetLabel = "Split Left",
            scale = 0.65f,
            offsetX = -140f,
            offsetY = 0f
        )
        assertEquals(com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9, repo.currentProject.value.aspectRatio)
        assertEquals(0.65f, repo.currentProject.value.findClip(targetClip.id)!!.baseTransform.scaleX, 0.01f)

        // 4. Upscale resolution to 4K
        repo.upscaleProjectResolution(
            targetResolution = com.kidgamer0022.supernova.model.ExportResolution.UHD_4K,
            clipId = targetClip.id,
            contrastBoost = 1.12f,
            saturationBoost = 1.08f
        )
        assertEquals(com.kidgamer0022.supernova.model.ExportResolution.UHD_4K, repo.currentProject.value.resolution)

        // 5. Cloud depth pass
        repo.applyDepthCloudPass(
            clipId = targetClip.id,
            depthMask = MaskConfig(name = "Cloud Depth Focus", shapeType = MaskShapeType.ELLIPSE, featherPx = 26f),
            depthEffect = com.kidgamer0022.supernova.model.VideoEffect(type = com.kidgamer0022.supernova.model.EffectType.GLOW, intensity = 0.42f, speed = 0.8f),
            parallaxScale = 1.06f
        )
        val depthClip = repo.currentProject.value.findClip(targetClip.id)!!
        assertTrue(depthClip.masks.any { it.name == "Cloud Depth Focus" })
        assertTrue(depthClip.effects.any { it.type == com.kidgamer0022.supernova.model.EffectType.GLOW })
    }

    @Test
    fun testAddLayerAutoTrackRoutingAndNewShapes() {
        val repo = ProjectRepository()
        val singleTrackProj = com.kidgamer0022.supernova.model.Project(
            title = "Single Track Project",
            aspectRatio = com.kidgamer0022.supernova.model.AspectRatio.PORTRAIT_9_16,
            tracks = listOf(
                com.kidgamer0022.supernova.model.Track(
                    id = "main_1",
                    name = "Video 1",
                    type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO
                )
            )
        )
        repo.createNewProject(singleTrackProj)

        // Add clips via blank trackId ("") matching AddLayerDialog behavior
        val audioClip = com.kidgamer0022.supernova.model.ClipItem(
            trackId = "",
            title = "Device Track.mp3",
            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
            mediaUri = "content://media/external/audio/media/42",
            startTimeMs = 500L,
            durationMs = 4000L,
            waveformSamples = listOf(0.2f, 0.7f, 0.5f)
        )
        val moonShapeClip = com.kidgamer0022.supernova.model.ClipItem(
            trackId = "",
            title = "Moon",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 1000L,
            durationMs = 3000L,
            shapeConfig = com.kidgamer0022.supernova.model.ShapeConfig(type = com.kidgamer0022.supernova.model.ShapeType.MOON)
        )
        val adjustmentClip = com.kidgamer0022.supernova.model.ClipItem(
            trackId = "",
            title = "Adjustment Layer",
            type = com.kidgamer0022.supernova.model.ClipType.ADJUSTMENT,
            startTimeMs = 0L,
            durationMs = 5000L
        )
        val nullClip = com.kidgamer0022.supernova.model.ClipItem(
            trackId = "",
            title = "Null Object",
            type = com.kidgamer0022.supernova.model.ClipType.NULL_OBJECT,
            startTimeMs = 0L,
            durationMs = 5000L
        )

        repo.addClipToTrack("", audioClip)
        repo.addClipToTrack("", moonShapeClip)
        repo.addClipToTrack("", adjustmentClip)
        repo.addClipToTrack("", nullClip)

        val updated = repo.currentProject.value
        val audioTrack = updated.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.AUDIO }
        val shapeTrack = updated.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.TEXT_STICKER }
        val fxTrack = updated.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.EFFECTS }

        assertNotNull(audioTrack)
        assertTrue(audioTrack!!.clips.any { it.title == "Device Track.mp3" && it.mediaUri == "content://media/external/audio/media/42" })
        assertNotNull(shapeTrack)
        assertTrue(shapeTrack!!.clips.any { it.shapeConfig?.type == com.kidgamer0022.supernova.model.ShapeType.MOON })
        assertNotNull(fxTrack)
        assertTrue(fxTrack!!.clips.any { it.type == com.kidgamer0022.supernova.model.ClipType.ADJUSTMENT })
        assertTrue(fxTrack.clips.any { it.type == com.kidgamer0022.supernova.model.ClipType.NULL_OBJECT })
        assertTrue(com.kidgamer0022.supernova.model.ShapeType.entries.size >= 22)
    }

    @Test
    fun testDeviceMediaScannerFallbackAndPersistence() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mediaItems = com.kidgamer0022.supernova.data.DeviceMediaScanner.loadDeviceAndStudioMedia(context)
        val audioItems = com.kidgamer0022.supernova.data.DeviceMediaScanner.loadDeviceAndStudioAudio(context)

        // Studio sample video fixtures are completely removed; only real device/imported items appear
        assertTrue(mediaItems.none { it.folderName.equals("Studio", ignoreCase = true) })
        assertTrue(mediaItems.none { it.title.contains("Studio", ignoreCase = true) && !it.isDeviceFile })

        // Verify transparent PNG bitmap decoding preserves ARGB_8888 alpha & detects .png as image
        val opts = com.kidgamer0022.supernova.data.DeviceMediaScanner.transparentBitmapOptions(1)
        assertEquals(android.graphics.Bitmap.Config.ARGB_8888, opts.inPreferredConfig)
        assertTrue(opts.inPremultiplied)
        assertFalse(com.kidgamer0022.supernova.data.DeviceMediaScanner.isVideoUri(context, "file:///tmp/logo_cutout.png", isVideoHint = true))
        assertTrue(com.kidgamer0022.supernova.data.DeviceMediaScanner.isVideoUri(context, "file:///tmp/scene.mp4", isVideoHint = false))

        assertTrue(audioItems.all { it.waveformSamples.isNotEmpty() })
    }

    @Test
    fun testGuestModeViewModelWithoutSignIn() {
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(
            repository = ProjectRepository(),
            firestoreRepository = null,
            currentUserId = null
        )
        assertEquals(com.kidgamer0022.supernova.ui.CloudSyncState.LocalOnly, vm.cloudSyncState.value)

        vm.createProject("Offline Local Edit", com.kidgamer0022.supernova.model.AspectRatio.PORTRAIT_9_16)
        assertEquals("Offline Local Edit", vm.currentProject.value.title)

        val videoClip = com.kidgamer0022.supernova.model.ClipItem(
            trackId = "",
            title = "CameraClip.mp4",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            mediaUri = "content://media/external/video/media/99",
            startTimeMs = 0L,
            durationMs = 4000L
        )
        vm.addClip(videoClip)
        val mainTrack = vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO }
        assertNotNull(mainTrack)
        assertTrue(mainTrack!!.clips.any { it.title == "CameraClip.mp4" })
    }

    @Test
    fun testKeyframeSliderAutoKeyframeAndInterpolation() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        // Create a fresh clip with no keyframes yet
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "kf_test_clip",
            trackId = "",
            title = "Hero Clip",
            startTimeMs = 0L,
            durationMs = 4000L
        )
        vm.addClip(clip)
        assertEquals("kf_test_clip", vm.selectedClipId.value)

        // 1. Adjusting unkeyframed clip sets absolute value (not delta!)
        vm.setActiveProperty(AnimatableProperty.OPACITY)
        vm.updatePropertyValue(AnimatableProperty.OPACITY, 0.5f)
        val afterOpacity = vm.currentProject.value.findClip("kf_test_clip")!!
        assertEquals(0.5f, afterOpacity.baseTransform.opacity, 0.01f)

        // 2. Toggle first Scale keyframe at 0ms (scale = 1.0f)
        vm.setActiveProperty(AnimatableProperty.SCALE)
        vm.seek(0L)
        vm.toggleKeyframeOnSelectedClip()
        assertTrue(vm.currentProject.value.findClip("kf_test_clip")!!.hasKeyframeAt(AnimatableProperty.SCALE, 0L))

        // 3. Seek to 2000ms and drag slider to 2.0f -> should auto-insert keyframe at 2000ms with value 2.0f
        vm.seek(2000L)
        vm.updatePropertyValue(AnimatableProperty.SCALE, 2.0f)
        val afterSecondKf = vm.currentProject.value.findClip("kf_test_clip")!!
        val scaleKfs = afterSecondKf.keyframeTracks[AnimatableProperty.SCALE]?.keyframes.orEmpty()
        assertEquals(2, scaleKfs.size)
        assertEquals(1.0f, scaleKfs[0].value, 0.01f)
        assertEquals(2.0f, scaleKfs[1].value, 0.01f)

        // 4. Evaluate midpoint (1000ms) -> should interpolate strictly between 1.0 and 2.0 (~1.5)
        val midTransform = KeyframeEvaluator.evaluateClipTransform(afterSecondKf, 1000L)
        assertTrue(midTransform.scaleX > 1.3f && midTransform.scaleX < 1.7f)

        // 5. Jump to previous / next keyframe
        vm.seek(1000L)
        vm.jumpToAdjacentKeyframe(next = true)
        assertEquals(2000L, vm.playbackEngine.currentTimeMs.value)
        vm.jumpToAdjacentKeyframe(next = false)
        assertEquals(0L, vm.playbackEngine.currentTimeMs.value)

        // 6. Toggling off both keyframes cleans up track
        vm.toggleKeyframeOnSelectedClip()
        vm.seek(2000L)
        vm.toggleKeyframeOnSelectedClip()
        val afterClear = vm.currentProject.value.findClip("kf_test_clip")!!
        assertFalse(afterClear.keyframeTracks.containsKey(AnimatableProperty.SCALE))
    }

    @Test
    fun testCanvasTransformDeltasUpdateKeyframes() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "canvas_kf_clip",
            trackId = "",
            title = "Motion Shape",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 0L,
            durationMs = 4000L,
            shapeConfig = com.kidgamer0022.supernova.model.ShapeConfig(type = com.kidgamer0022.supernova.model.ShapeType.STAR)
        )
        vm.addClip(clip)

        // Add initial Position X keyframe at 0ms
        vm.setActiveProperty(AnimatableProperty.POSITION_X)
        vm.seek(0L)
        vm.toggleKeyframeOnSelectedClip()

        // Move playhead to 1500ms and pan +50px twice -> should accumulate to +100px at 1500ms keyframe
        vm.seek(1500L)
        vm.updateClipTransform("canvas_kf_clip", panX = 50f, panY = 0f, zoom = 1.0f, rot = 0f)
        vm.updateClipTransform("canvas_kf_clip", panX = 50f, panY = 0f, zoom = 1.0f, rot = 0f)

        val updatedClip = vm.currentProject.value.findClip("canvas_kf_clip")!!
        val posXKfs = updatedClip.keyframeTracks[AnimatableProperty.POSITION_X]?.keyframes.orEmpty()
        assertEquals(2, posXKfs.size)
        assertEquals(0f, posXKfs[0].value, 0.1f)
        assertEquals(100f, posXKfs[1].value, 0.1f)

        val midPos = KeyframeEvaluator.evaluateClipTransform(updatedClip, 750L)
        assertEquals(50f, midPos.positionX, 2f)
    }

    @Test
    fun testDeviceMediaScannerDirectoryDiscovery() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photosDir = java.io.File(context.filesDir, "photos").apply { mkdirs() }
        val videosDir = java.io.File(context.filesDir, "videos").apply { mkdirs() }
        val audiosDir = java.io.File(context.filesDir, "audios").apply { mkdirs() }

        val testPhoto = java.io.File(photosDir, "sunset_snap.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val testVideo = java.io.File(videosDir, "clip_take1.mp4").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val testAudio = java.io.File(audiosDir, "voice_beat.mp3").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }

        try {
            val mediaItems = com.kidgamer0022.supernova.data.DeviceMediaScanner.loadDeviceAndStudioMedia(context)
            val audioItems = com.kidgamer0022.supernova.data.DeviceMediaScanner.loadDeviceAndStudioAudio(context)

            val foundPhoto = mediaItems.find { it.title == "sunset_snap.jpg" }
            val foundVideo = mediaItems.find { it.title == "clip_take1.mp4" }
            val foundAudio = audioItems.find { it.title == "voice_beat" }

            assertNotNull(foundPhoto)
            assertFalse(foundPhoto!!.isVideo)
            assertEquals("photos", foundPhoto.folderName)

            assertNotNull(foundVideo)
            assertTrue(foundVideo!!.isVideo)
            assertEquals("videos", foundVideo.folderName)

            assertNotNull(foundAudio)
            assertEquals("audios", foundAudio!!.folderName)
        } finally {
            testPhoto.delete()
            testVideo.delete()
            testAudio.delete()
        }
    }

    @Test
    fun testMultiSuiteCuratedEffectCatalogAndApplication() {
        val all = com.kidgamer0022.supernova.data.EffectCatalog.allPresets
        assertTrue("Expected curated effects >= 60, got ${all.size}", all.size >= 60)
        assertEquals("Curated preset names must be distinct", all.size, all.map { it.name }.distinct().size)
        assertEquals("Curated preset IDs must be distinct", all.size, all.map { it.id }.distinct().size)

        // All 50 EffectKernel entries should be covered in the catalog
        val coveredKernels = all.map { it.kernel }.toSet()
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.entries.toSet(), coveredKernels)

        val rgbMatches = com.kidgamer0022.supernova.data.EffectCatalog.filterPresets(
            category = "Filters",
            query = "Chromatic"
        )
        assertTrue(rgbMatches.isNotEmpty())

        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = ProjectRepository(seedSampleProjects = true))
        val firstClip = vm.currentProject.value.tracks.first().clips.first()
        vm.selectClip(firstClip.id)
        val initialFxCount = firstClip.effects.size

        vm.addEffectPreset(rgbMatches.first())
        val updatedClip = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(initialFxCount + 1, updatedClip.effects.size)
        assertEquals(rgbMatches.first().name, updatedClip.effects.last().effectiveName)
    }

    @Test
    fun testMesh3DPrimitivesObjParsingAndKeyframeEvaluation() {
        // 1. Built-in primitives & extruded 3D text
        val cube = com.kidgamer0022.supernova.engine.Mesh3DParser.buildPrimitiveMesh(com.kidgamer0022.supernova.model.Primitive3DShape.CUBE)
        assertEquals(8, cube.vertices.size)
        assertEquals(12, cube.faces.size)

        val textMesh = com.kidgamer0022.supernova.engine.Mesh3DParser.buildExtrudedTextMesh("NOVA", 0.6f)
        assertTrue(textMesh.vertices.isNotEmpty())
        assertTrue(textMesh.faces.isNotEmpty())

        // 2. Wavefront .obj parser (with quad triangulation & vertex normalization)
        val objSource = """
            # Simple quad prism
            v 0 0 0
            v 2 0 0
            v 2 2 0
            v 0 2 0
            v 0 0 2
            f 1 2 3 4
            f 1 2 5
        """.trimIndent()
        val parsedObj = com.kidgamer0022.supernova.engine.Mesh3DParser.parseObj(objSource, "custom_quad.obj")
        assertEquals(5, parsedObj.vertices.size)
        assertEquals(3, parsedObj.faces.size) // quad -> 2 tris + 1 tri

        // 3. 3D Model Clip Keyframe Evaluation (Yaw Y 0 -> 180 deg linearly)
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip3d = com.kidgamer0022.supernova.model.ClipItem(
            id = "mesh_3d_kf",
            trackId = "",
            title = "3D Cube",
            type = com.kidgamer0022.supernova.model.ClipType.MODEL_3D,
            startTimeMs = 0L,
            durationMs = 2000L,
            model3dConfig = com.kidgamer0022.supernova.model.Model3DConfig(
                source = com.kidgamer0022.supernova.model.Model3DSource.PRIMITIVE,
                primitiveShape = com.kidgamer0022.supernova.model.Primitive3DShape.CUBE,
                rotationY = 0f
            )
        )
        vm.addClip(clip3d)
        assertEquals(com.kidgamer0022.supernova.ui.EditorToolTab.MODEL_3D, vm.activeToolTab.value)

        vm.seek(0L)
        vm.toggleKeyframeForProperty(AnimatableProperty.ROTATION_Y_3D)
        vm.seek(2000L)
        vm.updatePropertyValue(AnimatableProperty.ROTATION_Y_3D, 180f)

        val updated3dClip = vm.currentProject.value.findClip("mesh_3d_kf")!!
        val mid3d = KeyframeEvaluator.evaluateModel3D(updated3dClip, 1000L)!!
        assertEquals(90f, mid3d.rotationY, 3f)
    }

    @Test
    fun testNoAutoSeededRandomProjectsAndPurge() = runBlocking {
        // 1. Default ProjectRepository has zero auto-seeded random projects
        val inMemoryRepo = ProjectRepository()
        assertTrue(inMemoryRepo.projects.value.isEmpty())
        assertTrue(inMemoryRepo.savedProjectEntities.first().isEmpty())

        // 2. Room-backed ProjectRepository purges old SEEDED_SAMPLE_IDS while keeping user projects
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.createInMemory(context)
        val dao = db.projectDao()
        val userProject = ProjectMappers.toEntity(
            com.kidgamer0022.supernova.model.Project(
                id = "custom_user_project",
                title = "My Personal Vlog",
                aspectRatio = com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9
            )
        )
        dao.insertProjects(ProjectMappers.getInitialEntities() + userProject)

        val repo = ProjectRepository(dao)
        kotlinx.coroutines.delay(300L)

        val remaining = dao.getAllProjects().first()
        assertEquals(1, remaining.size)
        assertEquals("custom_user_project", remaining.first().id)
        assertTrue(repo.projects.value.none { it.id in SampleProjects.SEEDED_SAMPLE_IDS })

        // Deleting the last user project leaves 0 projects
        repo.deleteProject("custom_user_project")
        kotlinx.coroutines.delay(250L)
        assertTrue(repo.projects.value.isEmpty())

        db.close()
    }

    @Test
    fun testVideoExporterDimensionsAndFileNameSanitization() {
        val portrait1080 = com.kidgamer0022.supernova.engine.VideoExporter.computeExportDimensions(
            com.kidgamer0022.supernova.model.AspectRatio.PORTRAIT_9_16,
            com.kidgamer0022.supernova.model.ExportResolution.FHD_1080P
        )
        assertEquals(1080 to 1920, portrait1080)

        val landscape720 = com.kidgamer0022.supernova.engine.VideoExporter.computeExportDimensions(
            com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9,
            com.kidgamer0022.supernova.model.ExportResolution.HD_720P
        )
        assertEquals(1280 to 720, landscape720)

        val square4k = com.kidgamer0022.supernova.engine.VideoExporter.computeExportDimensions(
            com.kidgamer0022.supernova.model.AspectRatio.SQUARE_1_1,
            com.kidgamer0022.supernova.model.ExportResolution.UHD_4K
        )
        assertEquals(2160 to 2160, square4k)

        val cinematic = com.kidgamer0022.supernova.engine.VideoExporter.computeExportDimensions(
            com.kidgamer0022.supernova.model.AspectRatio.CINEMATIC_21_9,
            com.kidgamer0022.supernova.model.ExportResolution.FHD_1080P
        )
        assertEquals(0, cinematic.first % 2)
        assertEquals(0, cinematic.second % 2)

        assertEquals("My_Summer_Vlog_2026", com.kidgamer0022.supernova.engine.VideoExporter.sanitizeFileName("  My Summer Vlog! (2026) "))
        assertEquals("NovaCut_Export", com.kidgamer0022.supernova.engine.VideoExporter.sanitizeFileName("   ///   "))
    }

    @Test
    fun testKeyframeDeletionByIdAndAtPlayhead() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "kf_del_clip",
            trackId = "",
            title = "Logo PNG",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 4000L
        )
        vm.addClip(clip)
        vm.setActiveProperty(AnimatableProperty.POSITION_X)

        vm.seek(0L)
        vm.toggleKeyframeOnSelectedClip()
        vm.seek(1000L)
        vm.updatePropertyValue(AnimatableProperty.POSITION_X, 120f)
        vm.seek(2500L)
        vm.updatePropertyValue(AnimatableProperty.POSITION_X, 240f)

        val beforeDel = vm.currentProject.value.findClip("kf_del_clip")!!
        val kfs = beforeDel.keyframeTracks[AnimatableProperty.POSITION_X]?.keyframes.orEmpty()
        assertEquals(3, kfs.size)

        // Delete middle keyframe explicitly by ID (bugfix verification)
        vm.deleteKeyframe(AnimatableProperty.POSITION_X, kfs[1].id)
        val afterMidDel = vm.currentProject.value.findClip("kf_del_clip")!!
        assertEquals(2, afterMidDel.keyframeTracks[AnimatableProperty.POSITION_X]?.keyframes?.size)

        // Delete remaining keyframe at time within 160ms tolerance
        vm.seek(2420L)
        vm.deleteKeyframeAtPlayhead(AnimatableProperty.POSITION_X)
        val afterPlayheadDel = vm.currentProject.value.findClip("kf_del_clip")!!
        assertEquals(1, afterPlayheadDel.keyframeTracks[AnimatableProperty.POSITION_X]?.keyframes?.size)

        // Undo restores keyframe
        vm.undo()
        val afterUndo = vm.currentProject.value.findClip("kf_del_clip")!!
        assertEquals(2, afterUndo.keyframeTracks[AnimatableProperty.POSITION_X]?.keyframes?.size)

        // Clear track removes property keyframe track completely
        vm.clearKeyframesForProperty(AnimatableProperty.POSITION_X)
        assertFalse(vm.currentProject.value.findClip("kf_del_clip")!!.keyframeTracks.containsKey(AnimatableProperty.POSITION_X))
    }

    @Test
    fun testMultiPointBreakpointEasingEvaluation() {
        val easing = EasingType.MultiPoint(
            points = listOf(
                com.kidgamer0022.supernova.model.CurveBreakpoint(0.25f, 0.85f),
                com.kidgamer0022.supernova.model.CurveBreakpoint(0.75f, 0.15f)
            )
        )
        assertEquals(0.0f, KeyframeEvaluator.evaluateEasing(0f, easing), 0.001f)
        assertEquals(1.0f, KeyframeEvaluator.evaluateEasing(1f, easing), 0.001f)
        assertEquals(0.85f, KeyframeEvaluator.evaluateEasing(0.25f, easing), 0.01f)
        assertEquals(0.15f, KeyframeEvaluator.evaluateEasing(0.75f, easing), 0.01f)
        assertEquals(0.50f, KeyframeEvaluator.evaluateEasing(0.50f, easing), 0.02f)
    }

    @Test
    fun testClipSpeedPitchAndReverseIncludingAudio() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val audioClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "audio_speed_clip",
            trackId = "",
            title = "Beat_120BPM.wav",
            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
            startTimeMs = 1000L,
            durationMs = 4000L,
            speed = 1.0f,
            preserveAudioPitch = true,
            isReversed = false
        )
        vm.addClip(audioClip)
        vm.selectClip("audio_speed_clip")

        vm.updateClipSpeed(
            speed = 2.0f,
            preserveAudioPitch = false,
            isReversed = true,
            adjustDuration = true
        )

        val updated = vm.currentProject.value.findClip("audio_speed_clip")!!
        assertEquals(2.0f, updated.speed, 0.01f)
        assertFalse(updated.preserveAudioPitch)
        assertTrue(updated.isReversed)
        assertEquals(2000L, updated.durationMs)

        // Source time mapping in reverse at 2x speed (local t=0 -> end=4000ms; local t=1000ms -> 2000ms)
        assertEquals(4000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(updated, 1000L))
        assertEquals(2000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(updated, 2000L))
    }

    @Test
    fun testTextTemplatesFontsAnimationsAndEvaluation() {
        val templates = com.kidgamer0022.supernova.ui.components.TextStyleRegistry.templates
        assertTrue(templates.size >= 8)
        com.kidgamer0022.supernova.model.TextFontChoice.entries.forEach { choice ->
            val fam = com.kidgamer0022.supernova.ui.components.TextStyleRegistry.composeFontFamily(choice)
            assertNotNull(fam)
        }

        val typewriterCfg = com.kidgamer0022.supernova.model.TextConfig(
            text = "HELLO WORLD",
            fontChoice = com.kidgamer0022.supernova.model.TextFontChoice.BEBAS_NEUE,
            animationType = com.kidgamer0022.supernova.model.TextAnimationType.TYPEWRITER,
            animationSpeed = 1.0f
        )
        val startFrame = com.kidgamer0022.supernova.ui.components.TextStyleRegistry.evaluateAnimatedText(typewriterCfg, 50L, 2000L)
        val endFrame = com.kidgamer0022.supernova.ui.components.TextStyleRegistry.evaluateAnimatedText(typewriterCfg, 1900L, 2000L)
        assertTrue(startFrame.visibleText.length < endFrame.visibleText.length)
        assertEquals("HELLO WORLD", endFrame.visibleText)
    }

    @Test
    fun testLibrary3DModelsTextureMixAndProjectJsonRoundtrip() {
        // 1. All library 3D models produce valid triangulated meshes
        com.kidgamer0022.supernova.model.Library3DModel.entries.forEach { model ->
            val mesh = com.kidgamer0022.supernova.engine.Mesh3DParser.buildLibraryMesh(model, 0.4f)
            assertTrue("${model.displayName} vertices empty", mesh.vertices.isNotEmpty())
            assertTrue("${model.displayName} faces empty", mesh.faces.isNotEmpty())
        }

        // 2. ProjectJsonCodec full lossless roundtrip for all new features
        val customClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_full_json",
            trackId = "t_main",
            title = "3D Rocket Textured",
            type = com.kidgamer0022.supernova.model.ClipType.MODEL_3D,
            startTimeMs = 500L,
            durationMs = 3000L,
            speed = 1.5f,
            preserveAudioPitch = false,
            isReversed = true,
            model3dConfig = com.kidgamer0022.supernova.model.Model3DConfig(
                source = com.kidgamer0022.supernova.model.Model3DSource.LIBRARY_MODEL,
                libraryModel = com.kidgamer0022.supernova.model.Library3DModel.ROCKET,
                imageUri = "content://media/external/images/media/77",
                textureMix = 0.72f
            ),
            textConfig = com.kidgamer0022.supernova.model.TextConfig(
                text = "MOTION TITLE",
                fontChoice = com.kidgamer0022.supernova.model.TextFontChoice.CINZEL,
                animationType = com.kidgamer0022.supernova.model.TextAnimationType.GLITCH_FLICKER,
                hasBackgroundPill = true
            ),
            keyframeTracks = mapOf(
                AnimatableProperty.SCALE to KeyframeTrack(
                    property = AnimatableProperty.SCALE,
                    keyframes = listOf(
                        Keyframe(
                            timeMs = 0L,
                            value = 1f,
                            easing = EasingType.MultiPoint(
                                listOf(com.kidgamer0022.supernova.model.CurveBreakpoint(0.4f, 0.9f))
                            )
                        ),
                        Keyframe(timeMs = 1500L, value = 2f)
                    )
                )
            ),
            cameraTrackPoints = listOf(
                com.kidgamer0022.supernova.model.CameraTrackPoint(timeMs = 0L, x = 0f, y = 0f, scale = 1f, confidence = 1f),
                com.kidgamer0022.supernova.model.CameraTrackPoint(timeMs = 1000L, x = 24f, y = -12f, scale = 1.05f, confidence = 0.92f)
            )
        )
        val project = com.kidgamer0022.supernova.model.Project(
            id = "proj_roundtrip",
            title = "Roundtrip Test",
            tracks = listOf(
                com.kidgamer0022.supernova.model.Track(
                    id = "t_main",
                    name = "Main",
                    type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
                    clips = listOf(customClip)
                )
            )
        )

        val json = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(project)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(json)
        assertNotNull(decoded)
        val dc = decoded!!.findClip("clip_full_json")!!
        assertEquals(1.5f, dc.speed, 0.01f)
        assertFalse(dc.preserveAudioPitch)
        assertTrue(dc.isReversed)
        assertEquals(com.kidgamer0022.supernova.model.Model3DSource.LIBRARY_MODEL, dc.model3dConfig?.source)
        assertEquals(com.kidgamer0022.supernova.model.Library3DModel.ROCKET, dc.model3dConfig?.libraryModel)
        assertEquals("content://media/external/images/media/77", dc.model3dConfig?.imageUri)
        assertEquals(0.72f, dc.model3dConfig?.textureMix ?: 0f, 0.01f)
        assertEquals(com.kidgamer0022.supernova.model.TextFontChoice.CINZEL, dc.textConfig?.fontChoice)
        assertEquals(com.kidgamer0022.supernova.model.TextAnimationType.GLITCH_FLICKER, dc.textConfig?.animationType)
        assertTrue(dc.textConfig?.hasBackgroundPill == true)
        val easing = dc.keyframeTracks[AnimatableProperty.SCALE]?.keyframes?.first()?.easing
        assertTrue(easing is EasingType.MultiPoint)
        assertEquals(0.4f, (easing as EasingType.MultiPoint).points.first().x, 0.01f)
        assertEquals(2, dc.cameraTrackPoints.size)
        assertEquals(24f, dc.cameraTrackPoints[1].x, 0.01f)
    }

    @Test
    fun testOpticalCameraTrackingAndApplyKeyframes() {
        val w = 96
        val h = 96
        fun makeFrame(featureX: Int, featureY: Int): IntArray {
            val grid = IntArray(w * h) { 20 }
            for (y in (featureY - 4)..(featureY + 4)) {
                for (x in (featureX - 4)..(featureX + 4)) {
                    if (x in 0 until w && y in 0 until h) {
                        grid[y * w + x] = 240
                    }
                }
            }
            return grid
        }
        val frames = listOf(
            0L to makeFrame(48, 48),
            500L to makeFrame(52, 49),
            1000L to makeFrame(56, 50)
        )
        val points = com.kidgamer0022.supernova.engine.CameraTracker.computeOpticalTrackPoints(
            lumaFrames = frames,
            gridW = w,
            gridH = h,
            roiNormX = 0.5f,
            roiNormY = 0.5f
        )
        assertEquals(3, points.size)
        assertEquals(0f, points[0].x, 0.01f)
        assertTrue("Expected positive X motion displacement, got ${points[2].x}", points[2].x > 5f)

        val repo = ProjectRepository()
        val srcClip = com.kidgamer0022.supernova.model.ClipItem(id = "src_vid", trackId = "", title = "Vid", startTimeMs = 0L, durationMs = 2000L)
        val tgtClip = com.kidgamer0022.supernova.model.ClipItem(id = "tgt_txt", trackId = "", title = "Tag", type = com.kidgamer0022.supernova.model.ClipType.TEXT, startTimeMs = 0L, durationMs = 2000L)
        repo.addClipToTrack("", srcClip)
        repo.addClipToTrack("", tgtClip)

        repo.applyCameraTracking(
            sourceClipId = "src_vid",
            targetClipId = "tgt_txt",
            points = points,
            applyTranslation = true,
            applyScale = false,
            stabilizeMode = false
        )
        val tracked = repo.currentProject.value.findClip("tgt_txt")!!
        assertEquals(3, tracked.cameraTrackPoints.size)
        val xKfs = tracked.keyframeTracks[AnimatableProperty.POSITION_X]?.keyframes.orEmpty()
        assertEquals(3, xKfs.size)
        assertTrue(xKfs.last().value > 5f)
    }

    @Test
    fun testEffectCatalogCategoriesAndColorCustomization() {
        val expectedBaseCategories = listOf(
            "All",
            "Animated Backgrounds",
            "Filters",
            "Blur",
            "Lighting",
            "Glitch & Retro",
            "Motion & Shake",
            "Distortion",
            "Atmosphere",
            "Color & Stylize",
            "Framing & HUD",
            "Background"
        )
        expectedBaseCategories.forEach { cat ->
            assertTrue("Missing base category $cat", com.kidgamer0022.supernova.data.EffectCatalog.categories.contains(cat))
        }
        val bannedBrands = listOf("alight", "gold motion", "ultra motion", "node video", "capcut")
        com.kidgamer0022.supernova.data.EffectCatalog.categories.forEach { cat ->
            bannedBrands.forEach { brand ->
                assertFalse("Unexpected brand '$brand' in category $cat", cat.contains(brand, ignoreCase = true))
            }
        }
        com.kidgamer0022.supernova.data.EffectCatalog.allPresets.forEach { preset ->
            assertFalse("Unexpected 'cyber' in ${preset.name}", preset.name.contains("cyber", ignoreCase = true))
            assertFalse("Unexpected 'cyber' in ${preset.description}", preset.description.contains("cyber", ignoreCase = true))
            bannedBrands.forEach { brand ->
                assertFalse("Unexpected brand '$brand' in ${preset.name}", preset.name.contains(brand, ignoreCase = true))
                assertFalse("Unexpected brand '$brand' in ${preset.description}", preset.description.contains(brand, ignoreCase = true))
            }
        }

        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = ProjectRepository(seedSampleProjects = true))
        val firstClip = vm.currentProject.value.tracks.first().clips.first()
        vm.selectClip(firstClip.id)
        val preset = com.kidgamer0022.supernova.data.EffectCatalog.allPresets.first()
        vm.addEffectPreset(preset)
        val addedFx = vm.currentProject.value.findClip(firstClip.id)!!.effects.last()
        vm.updateEffect(
            addedFx.copy(
                intensity = 0.8f,
                speed = 1.2f,
                paramA = 0.5f,
                paramB = 0.5f,
                colorHex = 0xFFFF2A85
            )
        )
        val updatedFx = vm.currentProject.value.findClip(firstClip.id)!!.effects.last()
        assertEquals(0xFFFF2A85, updatedFx.colorHex)
    }

    @Test
    fun testUnlimitedMultiLineExtruded3DText() {
        val longText = "MOTION STUDIO 3D\nPRO CREATOR EDITION 2026"
        assertTrue(longText.length > 20)
        val mesh = com.kidgamer0022.supernova.engine.Mesh3DParser.buildExtrudedTextMesh(longText, 0.45f)
        assertTrue(mesh.vertices.isNotEmpty())
        assertTrue(mesh.faces.isNotEmpty())

        val cfg = com.kidgamer0022.supernova.model.Model3DConfig(
            source = com.kidgamer0022.supernova.model.Model3DSource.EXTRUDED_TEXT,
            extrudedText = longText
        )
        assertEquals(longText, cfg.extrudedText)
    }

    @Test
    fun testMaskingCircleCornerBorderAndAspectCustomization() {
        val circleMask = MaskConfig(
            id = "circle_mask_1",
            shapeType = MaskShapeType.CIRCLE,
            positionX = 12f,
            positionY = -18f,
            aspectWidth = 1.4f,
            aspectHeight = 0.8f,
            cornerRadiusPx = 28f,
            opacity = 0.75f,
            borderWidthPx = 6f,
            borderColorHex = 0xFFFF4D6D
        )
        val evaluated = MaskCompositor.evaluateMask(
            mask = circleMask,
            currentTimeMs = 500L,
            clipStartTimeMs = 0L,
            clipWidth = 400f,
            clipHeight = 400f
        )
        assertEquals(12f, evaluated.positionX, 0.01f)
        assertEquals(-18f, evaluated.positionY, 0.01f)
        assertEquals(0.75f, evaluated.opacity, 0.01f)
        assertEquals(6f, evaluated.borderWidthPx, 0.01f)
        assertEquals(0xFFFF4D6D, evaluated.borderColorHex)
        assertFalse(evaluated.path.isEmpty)
    }

    @Test
    fun testUnifiedMoveKeyframePairingAndDeletion() {
        val repo = ProjectRepository()
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "move_clip",
            trackId = "",
            title = "Layer",
            startTimeMs = 0L,
            durationMs = 4000L
        )
        repo.addClipToTrack("", clip)

        // Toggling Move adds keyframes to both POSITION_X and POSITION_Y
        val added = repo.toggleMoveKeyframe("move_clip", 0L, currentX = 10f, currentY = -20f)
        assertTrue(added)
        repo.setMoveValues("move_clip", 1500L, posX = 110f, posY = 80f)

        val midEval = KeyframeEvaluator.evaluateClipTransform(repo.currentProject.value.findClip("move_clip")!!, 750L)
        assertEquals(60f, midEval.positionX, 2f)
        assertEquals(30f, midEval.positionY, 2f)

        // Delete Move keyframe at 1500ms removes both X and Y keyframes at that timestamp
        repo.deleteMoveKeyframeAtTime("move_clip", 1500L)
        val afterDelete = repo.currentProject.value.findClip("move_clip")!!
        assertEquals(1, afterDelete.keyframeTracks[AnimatableProperty.POSITION_X]?.keyframes?.size)
        assertEquals(1, afterDelete.keyframeTracks[AnimatableProperty.POSITION_Y]?.keyframes?.size)

        repo.clearMoveKeyframes("move_clip")
        val afterClear = repo.currentProject.value.findClip("move_clip")!!
        assertFalse(afterClear.keyframeTracks.containsKey(AnimatableProperty.POSITION_X))
        assertFalse(afterClear.keyframeTracks.containsKey(AnimatableProperty.POSITION_Y))
    }

    @Test
    fun testAutoBackgroundRemoverPreservesForegroundAndStripsBorder() {
        val bmp = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
        // White uniform background with opaque red center square
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val isCenter = x in 5..10 && y in 5..10
                bmp.setPixel(x, y, if (isCenter) android.graphics.Color.RED else android.graphics.Color.WHITE)
            }
        }
        val cutout = com.kidgamer0022.supernova.engine.AutoBackgroundRemover.stripBorderBackground(bmp)
        assertEquals(0, android.graphics.Color.alpha(cutout.getPixel(0, 0)))
        assertEquals(255, android.graphics.Color.alpha(cutout.getPixel(8, 8)))
        bmp.recycle()
        if (cutout !== bmp) cutout.recycle()
    }

    @Test
    fun testStillImageOverlayRoutingAndQuickTextLayer() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        // Main video first
        vm.addClip(
            com.kidgamer0022.supernova.model.ClipItem(
                id = "main_v1",
                trackId = "",
                title = "Scene.mp4",
                type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
                mediaUri = "content://media/video/1",
                startTimeMs = 0L,
                durationMs = 5000L
            )
        )
        // Transparent PNG overlapping main video should auto-route to OVERLAY track
        vm.addClip(
            com.kidgamer0022.supernova.model.ClipItem(
                id = "png_overlay",
                trackId = "",
                title = "badge.png",
                type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
                mediaUri = "file:///tmp/badge.png",
                startTimeMs = 500L,
                durationMs = 4000L
            )
        )
        val overlayTrack = vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.OVERLAY }
        assertNotNull(overlayTrack)
        assertTrue(overlayTrack!!.clips.any { it.id == "png_overlay" })

        // One-tap addQuickTextLayer creates a selectable TEXT clip without switching away from TIMELINE
        vm.addQuickTextLayer()
        val textTrack = vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.TEXT_STICKER }
        assertNotNull(textTrack)
        assertTrue(textTrack!!.clips.any { it.type == com.kidgamer0022.supernova.model.ClipType.TEXT })
        assertEquals(com.kidgamer0022.supernova.ui.EditorToolTab.TIMELINE, vm.activeToolTab.value)
    }

    @Test
    fun testMergeFromCloudPreservesLocalProjectsAndDeletedIds() = runBlocking {
        val repo = ProjectRepository()
        val localOnly = com.kidgamer0022.supernova.model.Project(id = "local_only", title = "Local Edit", updatedAt = 200L)
        val deletedLocal = com.kidgamer0022.supernova.model.Project(id = "deleted_id", title = "Old Edit", updatedAt = 100L)
        repo.createNewProject(localOnly)
        repo.createNewProject(deletedLocal)
        repo.deleteProject("deleted_id")

        val cloudProj = com.kidgamer0022.supernova.model.Project(id = "cloud_proj", title = "Cloud Edit", updatedAt = 300L)
        val staleDeletedFromCloud = com.kidgamer0022.supernova.model.Project(id = "deleted_id", title = "Old Edit", updatedAt = 150L)

        repo.mergeFromCloud(
            listOf(
                ProjectMappers.toEntity(cloudProj),
                ProjectMappers.toEntity(staleDeletedFromCloud)
            )
        )
        val ids = repo.projects.value.map { it.id }.toSet()
        assertTrue("Expected local_only preserved", "local_only" in ids)
        assertTrue("Expected cloud_proj merged", "cloud_proj" in ids)
        assertFalse("Expected deleted_id suppressed", "deleted_id" in ids)
    }

    @Test
    fun testMediaPermissionHelperAndManifestDeclarations() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val pkgInfo = app.packageManager.getPackageInfo(
            app.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue("Expected CAMERA permission in manifest", android.Manifest.permission.CAMERA in requested)
        assertTrue("Expected RECORD_AUDIO permission in manifest", android.Manifest.permission.RECORD_AUDIO in requested)

        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val helper = com.kidgamer0022.supernova.util.MediaPermissionHelper(app)

        // Initially neither permission granted
        shadowApp.denyPermissions(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO)
        assertFalse(helper.hasCameraPermission())
        assertFalse(helper.hasMicrophonePermission())
        assertEquals(2, helper.getMissingPermissions(com.kidgamer0022.supernova.util.MediaRecordingFeature.CAMERA_AND_MICROPHONE).size)
        assertTrue(helper.isPermanentlyDenied(activity = null, feature = com.kidgamer0022.supernova.util.MediaRecordingFeature.CAMERA_ONLY, hasRequestedBefore = true))
        assertFalse(helper.isPermanentlyDenied(activity = null, feature = com.kidgamer0022.supernova.util.MediaRecordingFeature.CAMERA_ONLY, hasRequestedBefore = false))

        // Grant microphone only
        shadowApp.grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        assertTrue(helper.hasRequiredPermissions(com.kidgamer0022.supernova.util.MediaRecordingFeature.MICROPHONE_ONLY))
        assertFalse(helper.hasRequiredPermissions(com.kidgamer0022.supernova.util.MediaRecordingFeature.CAMERA_AND_MICROPHONE))
        assertEquals(listOf(android.Manifest.permission.CAMERA), helper.getMissingPermissions(com.kidgamer0022.supernova.util.MediaRecordingFeature.CAMERA_AND_MICROPHONE).toList())

        // Grant camera as well
        shadowApp.grantPermissions(android.Manifest.permission.CAMERA)
        val fullSnapshot = helper.evaluateFeature(com.kidgamer0022.supernova.util.MediaRecordingFeature.CAMERA_AND_MICROPHONE)
        assertTrue(fullSnapshot.hasCameraPermission)
        assertTrue(fullSnapshot.hasMicrophonePermission)
        assertTrue(fullSnapshot.isFullyGranted)
        assertTrue(fullSnapshot.missingPermissions.isEmpty())

        // Verify App Settings fallback intent
        val settingsIntent = helper.createAppSettingsIntent()
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settingsIntent.action)
        assertEquals("package:${app.packageName}", settingsIntent.dataString)
    }

    @Test
    fun testVoiceOverEngineLifecycleAndTimelineAudioSync() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val recorder = com.kidgamer0022.supernova.engine.VoiceOverRecorderEngine(this)

        // Denied permission blocks recording with descriptive error
        shadowApp.denyPermissions(android.Manifest.permission.RECORD_AUDIO)
        assertFalse(recorder.startRecording(app))
        assertFalse(recorder.isRecording.value)
        assertNotNull(recorder.recorderError.value)

        // Granted permission starts recording; pause/resume/stop/clear work cleanly
        shadowApp.grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        assertTrue(recorder.startRecording(app))
        assertTrue(recorder.isRecording.value)

        recorder.pauseRecording()
        assertTrue(recorder.isPaused.value)
        recorder.resumeRecording()
        assertFalse(recorder.isPaused.value)

        val stopped = recorder.stopRecording()
        assertNotNull(stopped)
        assertFalse(recorder.isRecording.value)
        assertTrue(stopped!!.durationMs >= 800L)

        recorder.clearLastRecording()
        assertTrue(recorder.lastRecordedVoiceOver.value == null)

        // TimelineAudioPlayer handles paused state and nonexistent/active clips safely
        val audioPlayer = com.kidgamer0022.supernova.engine.TimelineAudioPlayer(app)
        val repo = ProjectRepository(seedSampleProjects = true)
        repo.importVoiceOverToProject(
            com.kidgamer0022.supernova.engine.RecordedVoiceOver(
                title = "Voiceover Missing File",
                durationMs = 2000L,
                waveformPoints = listOf(0.2f, 0.5f),
                fileUri = "file:///tmp/does_not_exist_vo.wav"
            ),
            playheadTimeMs = 0L
        )
        audioPlayer.sync(repo.currentProject.value, isPlaying = true, currentTimeMs = 500L)
        audioPlayer.sync(repo.currentProject.value, isPlaying = false, currentTimeMs = 500L)
        audioPlayer.releaseAll()
    }

    @Test
    fun testFirebaseResourcesAndInitializationConfigured() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val dbIdRes = app.resources.getIdentifier("firestore_database_id", "string", app.packageName)
        assertTrue("Expected firestore_database_id resource", dbIdRes != 0)
        assertTrue(app.getString(dbIdRes).isNotBlank())

        val googleAppIdRes = app.resources.getIdentifier("google_app_id", "string", app.packageName)
        val clientIdRes = app.resources.getIdentifier("default_web_client_id", "string", app.packageName)
        assertTrue("Expected google_app_id generated from google-services.json", googleAppIdRes != 0)
        assertTrue("Expected default_web_client_id generated from google-services.json", clientIdRes != 0)
        assertTrue(com.kidgamer0022.supernova.ui.auth.ensureFirebaseInitialized(app))
    }

    @Test
    fun testAppCheckConfigurationAndStaleDebugTokenCleanup() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        assertTrue(com.kidgamer0022.supernova.ui.auth.ensureFirebaseInitialized(app))
        val recaptchaRes = app.resources.getIdentifier("recaptcha_site_key", "string", app.packageName)
        assertTrue("Expected recaptcha_site_key resource from Firebase provisioning", recaptchaRes != 0)
        assertTrue(app.getString(recaptchaRes).isNotBlank())

        val persistenceKey = com.google.firebase.FirebaseApp.getInstance().persistenceKey
        val debugPrefs = app.getSharedPreferences("com.google.firebase.appcheck.debug.store.$persistenceKey", Context.MODE_PRIVATE)
        val metaPrefs = app.getSharedPreferences("motioncut_appcheck_meta", Context.MODE_PRIVATE)

        // 1. Stale unverified debug secret (e.g. from older physical-device install) is cleared when launching without intent token
        debugPrefs.edit().putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", "stale-random-uuid").commit()
        metaPrefs.edit().clear().commit()
        com.kidgamer0022.supernova.util.configureAppCheck(app, android.content.Intent())
        assertEquals(null, debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))

        // 2. Verified emulator intent token persists synchronously and survives subsequent launches without intent extra
        val intentWithToken = android.content.Intent().putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "verified-harness-token-123")
        com.kidgamer0022.supernova.util.configureAppCheck(app, intentWithToken)
        assertEquals("verified-harness-token-123", debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))
        assertTrue(metaPrefs.getBoolean("has_verified_intent_debug_token", false))

        com.kidgamer0022.supernova.util.configureAppCheck(app, android.content.Intent())
        assertEquals("verified-harness-token-123", debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))

        // 3. Manual physical-device debug token activates, persists across cold launches, and clears cleanly
        metaPrefs.edit().clear().commit()
        debugPrefs.edit().clear().commit()
        val manualToken = com.kidgamer0022.supernova.util.activateOrGetManualDebugToken(app)
        assertTrue(manualToken.isNotBlank())
        assertEquals(manualToken, com.kidgamer0022.supernova.util.getManualDebugToken(app))
        assertEquals(manualToken, debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))

        com.kidgamer0022.supernova.util.configureAppCheck(app, android.content.Intent())
        assertEquals(manualToken, debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))

        com.kidgamer0022.supernova.util.clearManualDebugToken(app)
        assertEquals(null, com.kidgamer0022.supernova.util.getManualDebugToken(app))
        assertEquals(null, debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))
    }

    @Test
    fun testEditorDockOptionsForDefaultAndClipSelectedStates() {
        val defaultOptions = com.kidgamer0022.supernova.ui.components.EditorDockOption.forSelectionState(hasSelectedClip = false)
        assertEquals(
            listOf(
                com.kidgamer0022.supernova.ui.components.EditorDockOption.ADD,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.EDIT,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.EFFECTS,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.FILTERS,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CAPTIONS
            ),
            defaultOptions
        )

        val clipSelectedOptions = com.kidgamer0022.supernova.ui.components.EditorDockOption.forSelectionState(hasSelectedClip = true)
        assertFalse(com.kidgamer0022.supernova.ui.components.EditorDockOption.entries.any { it.name == "CLIP_BEATS" })
        assertEquals(
            listOf(
                com.kidgamer0022.supernova.ui.components.EditorDockOption.ADD,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.LAYOUT,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.SPLIT_PARTS,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_SPLIT,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_TRANSFORM,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_LAYER_UP,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_VOLUME,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_ANIMATIONS,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_EFFECTS,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_DELETE,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_SPEED,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_CROP,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_DUPLICATE,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_REPLACE,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_FREEZE,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_REVERSE,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.LINK,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_UNLINK,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.REMOVE_BG,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.UPSCALE,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.COLORIZE,
                com.kidgamer0022.supernova.ui.components.EditorDockOption.DEPTH_CLOUD
            ),
            clipSelectedOptions
        )

        val tabLabels = com.kidgamer0022.supernova.ui.EditorToolTab.entries.map { it.label }
        assertTrue(tabLabels.contains("Transform"))
        assertFalse(tabLabels.contains("FX Stack"))
        assertFalse(tabLabels.contains("Masking"))
        assertFalse(tabLabels.contains("Text Studio"))
        assertFalse(tabLabels.contains("Null, Cam & Light"))
    }

    @Test
    fun testDefaultAndClipSelectedDockViewModelAndRepositoryActions() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val mainClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "dock_vid_1",
            trackId = "",
            title = "HeroShot.mp4",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            mediaUri = "content://media/video/501",
            startTimeMs = 0L,
            durationMs = 4000L,
            volume = 1.0f
        )
        vm.addClip(mainClip)
        vm.selectClip("dock_vid_1")

        // 1. AddLayerDialog tab targeting & reset
        vm.openAddLayerOnTab(com.kidgamer0022.supernova.ui.components.AddLayerTab.SHAPE)
        assertTrue(vm.showAddLayerDialog.value)
        assertEquals(com.kidgamer0022.supernova.ui.components.AddLayerTab.SHAPE, vm.initialAddLayerTab.value)
        vm.setShowAddLayer(false)
        assertFalse(vm.showAddLayerDialog.value)
        assertEquals(com.kidgamer0022.supernova.ui.components.AddLayerTab.MEDIA, vm.initialAddLayerTab.value)

        // 2. EffectLibrary category targeting & reset
        vm.openEffectLibraryCategory("Filters")
        assertTrue(vm.showEffectLibrarySheet.value)
        assertEquals("Filters", vm.initialEffectCategory.value)
        vm.setShowEffectLibrary(false)
        assertEquals("All", vm.initialEffectCategory.value)

        // 3. Volume update
        vm.updateSelectedClipVolume(1.5f)
        assertEquals(1.5f, vm.currentProject.value.findClip("dock_vid_1")!!.volume, 0.01f)

        // 4. Animations preset + reset
        vm.applySelectedClipAnimation("pop_zoom", "Pop Zoom")
        assertTrue(vm.currentProject.value.findClip("dock_vid_1")!!.keyframeTracks.containsKey(AnimatableProperty.SCALE))
        vm.applySelectedClipAnimation("none", "None")
        assertFalse(vm.currentProject.value.findClip("dock_vid_1")!!.keyframeTracks.containsKey(AnimatableProperty.SCALE))

        // 5. Beat markers (playhead pulse, BPM grid, clear)
        vm.seek(1000L)
        vm.addBeatAtPlayheadForSelectedClip()
        assertTrue(vm.currentProject.value.findClip("dock_vid_1")!!.keyframeTracks[AnimatableProperty.SCALE]!!.keyframes.isNotEmpty())
        vm.autoGenerateBeatsForSelectedClip(120)
        val beatKfs = vm.currentProject.value.findClip("dock_vid_1")!!.keyframeTracks[AnimatableProperty.SCALE]!!.keyframes
        assertTrue(beatKfs.size >= 6)
        vm.clearBeatsForSelectedClip()
        assertFalse(vm.currentProject.value.findClip("dock_vid_1")!!.keyframeTracks.containsKey(AnimatableProperty.SCALE))

        // 6. Replace clip picker & confirm replacement preserves clip ID & timing
        vm.openReplaceClipPicker()
        assertEquals("dock_vid_1", vm.replacingClipId.value)
        assertEquals(com.kidgamer0022.supernova.ui.components.AddLayerTab.MEDIA, vm.initialAddLayerTab.value)
        vm.onAddLayerClipConfirmed(
            com.kidgamer0022.supernova.model.ClipItem(
                trackId = "",
                title = "ReplacementTake.mp4",
                type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
                mediaUri = "content://media/video/999",
                startTimeMs = 0L,
                durationMs = 2500L
            )
        )
        val replaced = vm.currentProject.value.findClip("dock_vid_1")!!
        assertEquals("ReplacementTake.mp4", replaced.title)
        assertEquals("content://media/video/999", replaced.mediaUri)
        assertEquals(4000L, replaced.durationMs)
        assertTrue(vm.replacingClipId.value == null)

        // 7. Overlay toggle moves clip to OVERLAY track and back to MAIN_VIDEO
        vm.toggleSelectedClipOverlay()
        val overlayTrack = vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.OVERLAY }
        assertNotNull(overlayTrack)
        assertTrue(overlayTrack!!.clips.any { it.id == "dock_vid_1" })
        vm.toggleSelectedClipOverlay()
        val mainTrack = vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO }
        assertTrue(mainTrack!!.clips.any { it.id == "dock_vid_1" })

        // 8. Reverse toggle
        assertFalse(vm.currentProject.value.findClip("dock_vid_1")!!.isReversed)
        vm.toggleSelectedClipReverse()
        assertTrue(vm.currentProject.value.findClip("dock_vid_1")!!.isReversed)

        // 9. Unlink detaches audio from video clip with audible volume and mutes source video clip
        vm.unlinkSelectedClip()
        val afterUnlinkVid = vm.currentProject.value.findClip("dock_vid_1")!!
        assertEquals(0f, afterUnlinkVid.volume, 0.001f)
        val audioTrack = vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.AUDIO }
        assertNotNull(audioTrack)
        assertTrue(audioTrack!!.clips.any { it.title == "ReplacementTake.mp4 (Audio)" && it.volume > 0f })

        // 10. Freeze frame at midpoint creates Freeze + Resumed clips & supports Undo
        vm.seek(1500L)
        vm.freezeSelectedClipAtPlayhead()
        val afterFreezeMain = vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO }!!
        assertTrue(afterFreezeMain.clips.any { it.title.contains("(Freeze)") && it.durationMs == 2000L })
        assertTrue(afterFreezeMain.clips.any { it.title.contains("(Resumed)") })
        vm.undo()
        assertFalse(vm.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO }!!.clips.any { it.title.contains("(Freeze)") })
    }

    @Test
    fun testAnimatedBackgroundsCategoryStickersAndTemplates() {
        val animBgPresets = com.kidgamer0022.supernova.data.EffectCatalog.filterPresets(category = "Animated Backgrounds")
        assertTrue(animBgPresets.size >= 6)
        val expectedKernels = setOf(
            com.kidgamer0022.supernova.model.EffectKernel.PLASMA_WAVE,
            com.kidgamer0022.supernova.model.EffectKernel.AURORA_RIBBONS,
            com.kidgamer0022.supernova.model.EffectKernel.TUNNEL_RINGS,
            com.kidgamer0022.supernova.model.EffectKernel.STARFIELD_WARP,
            com.kidgamer0022.supernova.model.EffectKernel.LIQUID_MESH,
            com.kidgamer0022.supernova.model.EffectKernel.RADIAL_CHECKER
        )
        assertTrue(animBgPresets.map { it.kernel }.toSet().containsAll(expectedKernels))

        // Sticker enum & JSON roundtrip + track routing
        assertTrue(com.kidgamer0022.supernova.model.StickerType.entries.size >= 20)
        assertTrue(com.kidgamer0022.supernova.ui.components.AddLayerTab.entries.contains(com.kidgamer0022.supernova.ui.components.AddLayerTab.STICKERS))

        val repo = ProjectRepository()
        val stickerClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "stk_1",
            trackId = "",
            title = "NEW DROP",
            type = com.kidgamer0022.supernova.model.ClipType.STICKER,
            startTimeMs = 0L,
            durationMs = 3000L,
            stickerConfig = com.kidgamer0022.supernova.model.StickerConfig(
                type = com.kidgamer0022.supernova.model.StickerType.STAR_AWARD,
                primaryColorHex = 0xFFFFB020,
                accentColorHex = 0xFF111827,
                badgeText = "FRESH"
            )
        )
        repo.addClipToTrack("", stickerClip)
        val stickerTrack = repo.currentProject.value.tracks.find { it.type == com.kidgamer0022.supernova.model.TrackType.TEXT_STICKER }
        assertNotNull(stickerTrack)
        assertEquals("FRESH", stickerTrack!!.clips.first().stickerConfig?.badgeText)

        // Expanded marketplace templates + template project factory
        assertTrue(SampleMarketplaceData.getInitialMarketplaceItems().count { it.category == com.kidgamer0022.supernova.model.MarketplaceCategory.TEMPLATES } >= 5)
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = ProjectRepository())
        vm.createProjectFromTemplate(
            templateKey = "camera_rig",
            title = "Cam Rig Test",
            ratio = com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9,
            frameRate = com.kidgamer0022.supernova.model.FrameRate.FPS_24,
            resolution = com.kidgamer0022.supernova.model.ExportResolution.UHD_4K
        )
        val proj = vm.currentProject.value
        val allClips = proj.tracks.flatMap { it.clips }
        assertTrue(allClips.any { it.type == com.kidgamer0022.supernova.model.ClipType.NULL_OBJECT })
        assertTrue(allClips.any { it.type == com.kidgamer0022.supernova.model.ClipType.CAMERA })
        assertTrue(allClips.any { it.parentClipId != null })
    }

    @Test
    fun testNullParentLinkingCameraOptionsAndJsonCodecRoundtrip() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val nullClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "null_rig",
            trackId = "",
            title = "Master Null",
            type = com.kidgamer0022.supernova.model.ClipType.NULL_OBJECT,
            startTimeMs = 0L,
            durationMs = 5000L,
            baseTransform = com.kidgamer0022.supernova.model.TransformState(positionX = 40f, positionY = -20f, scaleX = 1.5f, scaleY = 1.5f, rotation = 15f),
            nullConfig = com.kidgamer0022.supernova.model.NullConfig(
                markerStyle = com.kidgamer0022.supernova.model.NullMarkerStyle.DIAMOND,
                influence = 1.0f,
                anchorOffsetX = 10f
            )
        )
        val childClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "child_layer",
            trackId = "",
            title = "Child Badge",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 0L,
            durationMs = 5000L,
            baseTransform = com.kidgamer0022.supernova.model.TransformState(positionX = 20f, positionY = 5f, scaleX = 1.0f, scaleY = 1.0f, rotation = 5f)
        )
        val cameraClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "cam_rig",
            trackId = "",
            title = "Main Cam",
            type = com.kidgamer0022.supernova.model.ClipType.CAMERA,
            startTimeMs = 0L,
            durationMs = 5000L,
            cameraConfig = com.kidgamer0022.supernova.model.CameraConfig(
                zoom = 1.4f,
                panX = 25f,
                motionPreset = com.kidgamer0022.supernova.model.CameraMotionPreset.PUSH_IN,
                vignette = 0.35f
            )
        )

        vm.addClip(nullClip)
        vm.addClip(childClip)
        vm.addClip(cameraClip)
        assertEquals(com.kidgamer0022.supernova.ui.EditorToolTab.TIMELINE, vm.activeToolTab.value)

        // Link child -> null, verify cycle rejection
        vm.linkClipToParent("child_layer", "null_rig")
        assertEquals("null_rig", vm.currentProject.value.findClip("child_layer")?.parentClipId)
        assertFalse(repo.linkClipToParent("null_rig", "child_layer"))
        assertFalse(repo.linkClipToParent("child_layer", "child_layer"))

        // Evaluate world transform inherits Null position, scale, rotation, anchor pivot
        val world = KeyframeEvaluator.evaluateClipWorldTransform(
            clip = vm.currentProject.value.findClip("child_layer")!!,
            project = vm.currentProject.value,
            currentTimeMs = 1000L
        )
        // rel = ((20 - 10) * 1.5, (5 - 0) * 1.5) = (15, 7.5), rotated +15 deg around pivot(10, 0) + (40, -20)
        val rad15 = Math.toRadians(15.0)
        val expectedX = 10f + (15f * kotlin.math.cos(rad15).toFloat() - 7.5f * kotlin.math.sin(rad15).toFloat()) + 40f
        val expectedY = 0f + (15f * kotlin.math.sin(rad15).toFloat() + 7.5f * kotlin.math.cos(rad15).toFloat()) - 20f
        assertEquals(expectedX, world.positionX, 0.5f)
        assertEquals(expectedY, world.positionY, 0.5f)
        assertEquals(1.5f, world.scaleX, 0.05f)
        assertEquals(20f, world.rotation, 0.5f)

        // Active camera evaluation applies zoom + motion preset
        val camEval = KeyframeEvaluator.evaluateActiveCameraTransform(vm.currentProject.value, 2500L)
        assertTrue(camEval.zoom > 1.4f)
        assertEquals(25f, camEval.panX, 0.5f)
        assertEquals(0.35f, camEval.vignette, 0.01f)

        // JSON persistence roundtrip
        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        assertEquals("null_rig", decoded.findClip("child_layer")?.parentClipId)
        assertEquals(com.kidgamer0022.supernova.model.NullMarkerStyle.DIAMOND, decoded.findClip("null_rig")?.nullConfig?.markerStyle)
        assertEquals(com.kidgamer0022.supernova.model.CameraMotionPreset.PUSH_IN, decoded.findClip("cam_rig")?.cameraConfig?.motionPreset)
    }

    @Test
    fun testClipScopedEffectsAndColorGradingIsolation() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val clipA = com.kidgamer0022.supernova.model.ClipItem(id = "clip_a", trackId = "", title = "Clip A", startTimeMs = 0L, durationMs = 3000L)
        val clipB = com.kidgamer0022.supernova.model.ClipItem(id = "clip_b", trackId = "", title = "Clip B", startTimeMs = 3000L, durationMs = 3000L)
        vm.addClip(clipA)
        vm.addClip(clipB)

        vm.selectClip("clip_a")
        val fxPreset = com.kidgamer0022.supernova.data.EffectCatalog.allPresets.first()
        vm.addEffectPreset(fxPreset)
        vm.updateColorGrading(ColorGradingSettings(contrast = 1.6f, saturation = 0.2f))

        val loadedA = vm.currentProject.value.findClip("clip_a")!!
        val loadedB = vm.currentProject.value.findClip("clip_b")!!
        assertEquals(1, loadedA.effects.size)
        assertEquals(0, loadedB.effects.size)
        assertEquals(1.6f, loadedA.colorGrading.contrast, 0.01f)
        assertEquals(1.0f, loadedB.colorGrading.contrast, 0.01f)
        assertEquals(1.0f, vm.currentProject.value.masterColorGrading.contrast, 0.01f)
    }

    @Test
    fun testAppThemesDefaultMonochromeAndPersistence() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        app.getSharedPreferences("motioncut_theme_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        // Default theme preset is MONOCHROME (Black & White)
        assertEquals(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MONOCHROME, com.kidgamer0022.supernova.ui.theme.ThemeManager.currentTheme.value)
        val bwPalette = com.kidgamer0022.supernova.ui.theme.paletteForPreset(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MONOCHROME)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), bwPalette.darkBg)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFFFF), bwPalette.accentPrimary)

        com.kidgamer0022.supernova.ui.theme.ThemeManager.setTheme(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MINIMAL_LIGHT, app)
        assertEquals(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MINIMAL_LIGHT, com.kidgamer0022.supernova.ui.theme.ThemeManager.currentTheme.value)
        assertTrue(com.kidgamer0022.supernova.ui.theme.paletteForPreset(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MINIMAL_LIGHT).isLight)

        // Restore default Monochrome for subsequent tests
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setTheme(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MONOCHROME, app)
    }

    @Test
    fun testLightElementCustomizationPivotKeyframesAndVelocityCurves() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        vm.createQuickLightClip()
        assertEquals(com.kidgamer0022.supernova.ui.EditorToolTab.TIMELINE, vm.activeToolTab.value)
        val lightClip = vm.currentProject.value.tracks.flatMap { it.clips }
            .firstOrNull { it.type == com.kidgamer0022.supernova.model.ClipType.LIGHT }
        assertNotNull(lightClip)

        val customLight = com.kidgamer0022.supernova.model.LightConfig(
            type = com.kidgamer0022.supernova.model.LightType.SPOTLIGHT,
            colorHex = 0xFF38BDF8,
            intensity = 1.6f,
            radius = 280f,
            angleDegrees = -30f,
            coneSpreadDegrees = 55f,
            feather = 0.45f
        )
        vm.updateLightConfig(lightClip!!.id, customLight)
        val updatedLight = vm.currentProject.value.findClip(lightClip.id)!!
        assertEquals(com.kidgamer0022.supernova.model.LightType.SPOTLIGHT, updatedLight.lightConfig?.type)
        assertEquals(1.6f, updatedLight.lightConfig?.intensity ?: 0f, 0.01f)

        // Pivot keyframes & evaluation (first toggle creates anchor KF; subsequent setPivotPosition auto-keyframes)
        vm.selectClip(lightClip.id)
        vm.seek(0L)
        vm.setPivotPosition(-100f, 50f)
        vm.togglePivotKeyframe()
        vm.seek(2000L)
        vm.setPivotPosition(100f, -50f)

        val midTransform = KeyframeEvaluator.evaluateClipTransform(
            vm.currentProject.value.findClip(lightClip.id)!!,
            1000L
        )
        assertEquals(0f, midTransform.pivotX, 1.5f)
        assertEquals(0f, midTransform.pivotY, 1.5f)

        // Velocity curve profile on EaseInOut easing
        val profile = KeyframeEvaluator.evaluateVelocityProfile(EasingType.EaseInOut, steps = 30)
        assertEquals(31, profile.size)
        // EaseInOut has peak velocity around the midpoint and near-zero velocity at ends
        val startVel = profile.first()
        val midVel = profile[profile.size / 2]
        val endVel = profile.last()
        assertTrue("Midpoint velocity ($midVel) should exceed start ($startVel) & end ($endVel)", midVel > startVel && midVel > endVel)

        // JSON persistence roundtrip preserves LightConfig + Pivot keyframes
        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        val decodedLight = decoded.findClip(lightClip.id)!!
        assertEquals(com.kidgamer0022.supernova.model.LightType.SPOTLIGHT, decodedLight.lightConfig?.type)
        assertEquals(55f, decodedLight.lightConfig?.coneSpreadDegrees ?: 0f, 0.1f)
        assertTrue(decodedLight.keyframeTracks.containsKey(AnimatableProperty.PIVOT_X))
        assertTrue(decodedLight.keyframeTracks.containsKey(AnimatableProperty.PIVOT_Y))
    }

    @Test
    fun testTransitionsBlendModesMotionBlurSpeedRampAndJsonRoundtrip() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "pro_clip_1",
            trackId = "",
            title = "Action Shot",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 0L,
            durationMs = 4000L,
            keyframeTracks = mapOf(
                AnimatableProperty.POSITION_X to KeyframeTrack(
                    property = AnimatableProperty.POSITION_X,
                    keyframes = listOf(
                        Keyframe(timeMs = 0L, value = 0f),
                        Keyframe(timeMs = 1000L, value = 300f)
                    )
                )
            )
        )
        vm.addClip(clip)
        vm.selectClip("pro_clip_1")

        // Blend Mode + Motion Blur + Transition + Speed Ramp
        vm.updateClipBlendMode("pro_clip_1", com.kidgamer0022.supernova.model.ClipBlendMode.SCREEN)
        vm.updateClipMotionBlur("pro_clip_1", com.kidgamer0022.supernova.model.MotionBlurConfig(enabled = true, intensity = 0.7f, shutterAngle = 220f))
        vm.setClipTransition("pro_clip_1", com.kidgamer0022.supernova.model.ClipTransition(type = com.kidgamer0022.supernova.model.TransitionType.ZOOM_IN, durationMs = 800L))
        val ramp = listOf(
            com.kidgamer0022.supernova.model.SpeedRampPoint(0.0f, 1.0f),
            com.kidgamer0022.supernova.model.SpeedRampPoint(0.5f, 3.0f),
            com.kidgamer0022.supernova.model.SpeedRampPoint(1.0f, 1.0f)
        )
        vm.updateClipSpeedRamp(ramp)

        val updated = vm.currentProject.value.findClip("pro_clip_1")!!
        assertEquals(com.kidgamer0022.supernova.model.ClipBlendMode.SCREEN, updated.blendMode)
        assertTrue(updated.motionBlur.enabled)
        assertEquals(220f, updated.motionBlur.shutterAngle, 0.1f)
        assertEquals(com.kidgamer0022.supernova.model.TransitionType.ZOOM_IN, updated.inTransition?.type)
        assertEquals(3, updated.speedRampPoints.size)

        // Transition evaluation at t = 400ms (halfway through 800ms ZOOM_IN)
        val transEval = KeyframeEvaluator.evaluateInTransition(updated, 400L)
        assertNotNull(transEval)
        assertEquals(com.kidgamer0022.supernova.model.TransitionType.ZOOM_IN, transEval!!.first)
        assertEquals(0.5f, transEval.second, 0.02f)

        // Speed ramp evaluation at normalized 0.5 -> ~3.0x; source time advances faster than 1x
        assertEquals(3.0f, KeyframeEvaluator.evaluateSpeedRampFactor(updated.speedRampPoints, 0.5f), 0.05f)
        val srcMid = KeyframeEvaluator.mapTimelineToSourceTimeMs(updated, 2000L)
        assertTrue("Expected speed-ramped source time > 2000ms, got $srcMid", srcMid > 2000L)

        // Motion blur velocity delta should be positive while moving on X
        val (dx, _) = KeyframeEvaluator.evaluateClipVelocityDelta(updated, vm.currentProject.value, 500L)
        assertTrue("Expected positive X velocity delta, got $dx", dx > 0f)

        // JSON persistence roundtrip
        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        val decodedClip = decoded.findClip("pro_clip_1")!!
        assertEquals(com.kidgamer0022.supernova.model.ClipBlendMode.SCREEN, decodedClip.blendMode)
        assertTrue(decodedClip.motionBlur.enabled)
        assertEquals(com.kidgamer0022.supernova.model.TransitionType.ZOOM_IN, decodedClip.inTransition?.type)
        assertEquals(3, decodedClip.speedRampPoints.size)
    }

    @Test
    fun testMagneticSnappingRamPreviewProxiesAudioAutoCaptionsAndBatchExport() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowMainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val clipA = com.kidgamer0022.supernova.model.ClipItem(
            id = "snap_a",
            trackId = "",
            title = "Clip A",
            type = com.kidgamer0022.supernova.model.ClipType.COLOR_BG,
            startTimeMs = 0L,
            durationMs = 2000L
        )
        val clipB = com.kidgamer0022.supernova.model.ClipItem(
            id = "snap_b",
            trackId = "",
            title = "Clip B",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 3000L,
            durationMs = 1500L
        )
        val audioClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "aud_voice",
            trackId = "",
            title = "Host Intro Audio",
            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
            startTimeMs = 500L,
            durationMs = 2500L,
            waveformSamples = listOf(0.2f, 0.85f, 0.9f, 0.4f)
        )
        vm.addClip(clipA)
        vm.addClip(clipB)
        vm.addClip(audioClip)

        // Magnetic Snapping pulls 2090ms directly to Clip A end edge 2000ms
        assertTrue(vm.isMagneticSnapEnabled.value)
        vm.moveClipWithMagneticSnap("snap_b", 2090L)
        assertEquals(2000L, vm.currentProject.value.findClip("snap_b")?.startTimeMs)

        // With snap off, free placement preserves exact timestamp
        vm.toggleMagneticSnap()
        assertFalse(vm.isMagneticSnapEnabled.value)
        vm.moveClipWithMagneticSnap("snap_b", 2090L)
        assertEquals(2090L, vm.currentProject.value.findClip("snap_b")?.startTimeMs)

        // 720p Proxy generation creates real local file and marks clip READY
        vm.generateProxyForClip(app, "snap_a")
        val deadline = System.currentTimeMillis() + 4000L
        while (vm.currentProject.value.findClip("snap_a")?.proxyStatus != com.kidgamer0022.supernova.model.ProxyStatus.READY &&
            System.currentTimeMillis() < deadline
        ) {
            Thread.sleep(25)
            shadowMainLooper.idle()
        }
        val proxiedClip = vm.currentProject.value.findClip("snap_a")!!
        assertEquals(com.kidgamer0022.supernova.model.ProxyStatus.READY, proxiedClip.proxyStatus)
        assertNotNull(proxiedClip.proxyUri)
        assertTrue(vm.useProxies.value)

        // RAM Preview builds transform cache slices
        vm.toggleRamPreview()
        val ramDeadline = System.currentTimeMillis() + 3000L
        while (vm.ramCacheProgress.value < 1f && System.currentTimeMillis() < ramDeadline) {
            Thread.sleep(20)
            shadowMainLooper.idle()
        }
        assertTrue(vm.ramPreviewEnabled.value)
        assertEquals(1f, vm.ramCacheProgress.value, 0.01f)
        assertNotNull(vm.getCachedRamTransform(500L, "snap_a"))

        // Auto-caption from audio tracks inserts kinetic captions at audio start
        vm.autoCaptionFromAudioTracks("Bold Highlight")
        val capDeadline = System.currentTimeMillis() + 4000L
        while (vm.isAiProcessing.value && System.currentTimeMillis() < capDeadline) {
            Thread.sleep(25)
            shadowMainLooper.idle()
        }
        shadowMainLooper.idle()
        val textClips = vm.currentProject.value.tracks
            .filter { it.type == com.kidgamer0022.supernova.model.TrackType.TEXT_STICKER }
            .flatMap { it.clips }
        assertTrue("Expected auto-captions added to TEXT_STICKER track", textClips.isNotEmpty())

        // Export Presets & Batch Queue management
        val initialPresetCount = vm.exportPresets.value.size
        vm.saveExportPreset("Custom 24Mbps", com.kidgamer0022.supernova.model.ExportResolution.FHD_1080P, com.kidgamer0022.supernova.model.FrameRate.FPS_60, 24f)
        assertEquals(initialPresetCount + 1, vm.exportPresets.value.size)
        assertTrue(vm.exportPresets.value.any { it.name == "Custom 24Mbps" && it.bitrateMbps == 24f })

        vm.addProjectToBatchQueue(vm.currentProject.value, com.kidgamer0022.supernova.model.ExportResolution.HD_720P, com.kidgamer0022.supernova.model.FrameRate.FPS_30, 8f)
        assertEquals(1, vm.batchExportQueue.value.size)
        val jobId = vm.batchExportQueue.value.first().id
        vm.removeBatchJob(jobId)
        assertTrue(vm.batchExportQueue.value.isEmpty())
    }

    @Test
    fun testHardwareRenderPipelineCullingCachingScaleAndTexturePool() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.clearAll()

        val visibleActive = com.kidgamer0022.supernova.model.ClipItem(
            id = "vis_active",
            trackId = "t_main",
            title = "Active BG",
            type = com.kidgamer0022.supernova.model.ClipType.COLOR_BG,
            startTimeMs = 0L,
            durationMs = 4000L,
            baseTransform = com.kidgamer0022.supernova.model.TransformState(positionX = 10f, opacity = 0.9f),
            colorGrading = ColorGradingSettings(contrast = 1.25f, saturation = 1.15f)
        )
        val zeroAlphaUnselected = com.kidgamer0022.supernova.model.ClipItem(
            id = "alpha_culled",
            trackId = "t_main",
            title = "Zero Alpha",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 0L,
            durationMs = 4000L,
            baseTransform = com.kidgamer0022.supernova.model.TransformState(opacity = 0f)
        )
        val outOfRange = com.kidgamer0022.supernova.model.ClipItem(
            id = "out_of_range",
            trackId = "t_main",
            title = "Future Clip",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 2500L,
            durationMs = 1500L
        )
        val hiddenTrackClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "hidden_track_clip",
            trackId = "t_hidden",
            title = "Hidden Layer",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 0L,
            durationMs = 4000L
        )
        val cameraClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "cam_1",
            trackId = "t_main",
            title = "Main Cam",
            type = com.kidgamer0022.supernova.model.ClipType.CAMERA,
            startTimeMs = 0L,
            durationMs = 4000L
        )

        val project = com.kidgamer0022.supernova.model.Project(
            id = "hw_test_proj",
            title = "HW Pipeline Test",
            tracks = listOf(
                com.kidgamer0022.supernova.model.Track(
                    id = "t_main",
                    name = "Main",
                    type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
                    isVisible = true,
                    clips = listOf(visibleActive, zeroAlphaUnselected, outOfRange, cameraClip)
                ),
                com.kidgamer0022.supernova.model.Track(
                    id = "t_hidden",
                    name = "Hidden",
                    type = com.kidgamer0022.supernova.model.TrackType.OVERLAY,
                    isVisible = false,
                    clips = listOf(hiddenTrackClip)
                )
            )
        )

        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()

        // 1. Track visibility, time-range, camera, and zero-alpha culling
        val plan = pipeline.buildFramePlan(
            project = project,
            currentTimeMs = 500L,
            selectedClipId = null
        )
        assertEquals(1, plan.layers.size)
        assertEquals("vis_active", plan.layers.first().clip.id)
        assertEquals(4, plan.culledCount)

        // Zero-alpha clip stays visible when selected (so user can inspect selection box)
        val selectedPlan = pipeline.buildFramePlan(
            project = project,
            currentTimeMs = 500L,
            selectedClipId = "alpha_culled"
        )
        assertEquals(2, selectedPlan.layers.size)
        assertEquals(3, selectedPlan.culledCount)

        // 2. LRU ColorFilter / ColorMatrix cache reuses identical entry
        val grading = ColorGradingSettings(contrast = 1.35f, saturation = 0.8f)
        val entry1 = pipeline.getCachedColorFilterEntry(grading)
        val entry2 = pipeline.getCachedColorFilterEntry(grading)
        assertTrue("Expected cached ColorFilter identity reuse", entry1.first === entry2.first)
        assertTrue("Expected cached ColorMatrix float array reuse", entry1.second === entry2.second)

        // 3. RAM transform lookup fast-path overrides evaluated world transform
        val ramOverride = com.kidgamer0022.supernova.model.TransformState(positionX = 123f, positionY = -45f, scaleX = 2.2f, opacity = 0.8f)
        val fastPlan = pipeline.buildFramePlan(
            project = project,
            currentTimeMs = 500L,
            selectedClipId = null,
            cachedTransformLookup = { id -> if (id == "vis_active") ramOverride else null }
        )
        assertEquals(123f, fastPlan.layers.first().worldTransform.positionX, 0.01f)
        assertEquals(2.2f, fastPlan.layers.first().effectiveScaleX, 0.01f)

        // 4. PreviewRenderScale cycling & ViewModel hardware toggle telemetry
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = ProjectRepository())
        assertTrue(vm.hardwareAccelerationEnabled.value)
        assertEquals(com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.FULL, vm.previewRenderScale.value)
        assertEquals(com.kidgamer0022.supernova.engine.gpu.HardwareBackend.RENDER_NODE_HW, vm.pipelineTelemetry.value.backend)

        vm.cyclePreviewRenderScale()
        assertEquals(com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.HALF, vm.previewRenderScale.value)
        vm.cyclePreviewRenderScale()
        assertEquals(com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.QUARTER, vm.previewRenderScale.value)
        vm.cyclePreviewRenderScale()
        assertEquals(com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.FULL, vm.previewRenderScale.value)

        vm.toggleHardwareAcceleration()
        assertFalse(vm.hardwareAccelerationEnabled.value)
        assertEquals(com.kidgamer0022.supernova.engine.gpu.HardwareBackend.SOFTWARE_COMPAT, vm.pipelineTelemetry.value.backend)
        vm.toggleHardwareAcceleration()
        assertTrue(vm.hardwareAccelerationEnabled.value)

        // 5. GpuTexturePool downsamples high-res image for QUARTER scale and tracks hits/misses + micro-thumbs
        val tmpPng = java.io.File(app.cacheDir, "hw_highres_test.png")
        val bigBmp = android.graphics.Bitmap.createBitmap(2048, 1024, android.graphics.Bitmap.Config.ARGB_8888)
        java.io.FileOutputStream(tmpPng).use { fos ->
            bigBmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, fos)
        }
        bigBmp.recycle()

        try {
            val uriStr = android.net.Uri.fromFile(tmpPng).toString()
            val quarterBmp = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.decodeOrFetchPreviewFrame(
                context = app,
                uriString = uriStr,
                isVideoHint = false,
                sourceTimeMs = 0L,
                previewScale = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.QUARTER
            )
            assertNotNull(quarterBmp)
            assertTrue(
                "Expected QUARTER max edge <= 540, got ${quarterBmp!!.width}x${quarterBmp.height}",
                maxOf(quarterBmp.width, quarterBmp.height) <= 540
            )
            assertEquals(1, com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.misses.get())

            // Second lookup hits LRU cache without re-decoding
            val cachedBmp = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.decodeOrFetchPreviewFrame(
                context = app,
                uriString = uriStr,
                isVideoHint = false,
                sourceTimeMs = 0L,
                previewScale = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.QUARTER
            )
            assertTrue(cachedBmp === quarterBmp)
            assertEquals(1, com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.hits.get())

            // Timeline micro-thumbnail capped at <= 112px
            val thumbBmp = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.decodeOrFetchTimelineThumbnail(
                context = app,
                uriString = uriStr,
                isVideoHint = false
            )
            assertNotNull(thumbBmp)
            assertTrue(
                "Expected timeline thumb max edge <= 112, got ${thumbBmp!!.width}x${thumbBmp.height}",
                maxOf(thumbBmp.width, thumbBmp.height) <= 112
            )
            assertTrue(com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.estimatedMemoryKb() > 0)
            val keyframeResId = app.resources.getIdentifier("ic_keyframe_custom", "drawable", app.packageName)
            assertTrue("Expected ic_keyframe_custom drawable resource to exist", keyframeResId != 0)
        } finally {
            tmpPng.delete()
            com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.clearAll()
        }
    }

    @Test
    fun testExpanded68EffectCatalogCustomizationsAndJsonRoundtrip() {
        val presets = com.kidgamer0022.supernova.data.EffectCatalog.allPresets
        assertEquals(69, com.kidgamer0022.supernova.model.EffectKernel.entries.size)
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.entries.toSet(), presets.map { it.kernel }.toSet())

        val bannedTokens = listOf("cyber", "alight", "gold motion", "ultra motion", "node video", "capcut")
        presets.forEach { preset ->
            val blob = "${preset.name} ${preset.description} ${preset.tags.joinToString(" ")}".lowercase()
            bannedTokens.forEach { token ->
                assertFalse("Preset '${preset.name}' contains banned token '$token'", blob.contains(token))
            }
        }

        val customPreset = presets.first { it.kernel == com.kidgamer0022.supernova.model.EffectKernel.PRISM_BEAM }
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "fx_cust_clip",
            trackId = "",
            title = "Shot 1",
            startTimeMs = 0L,
            durationMs = 3000L
        )
        vm.addClip(clip)
        vm.selectClip("fx_cust_clip")
        vm.addEffectPreset(customPreset)

        val applied = vm.currentProject.value.findClip("fx_cust_clip")!!.effects.last()
        assertEquals(customPreset.defaultParamC, applied.paramC, 0.001f)
        assertEquals(customPreset.paramCLabel, applied.paramCLabel)
        assertEquals(customPreset.defaultSecondaryColorHex, applied.secondaryColorHex)
        assertEquals(customPreset.supportsSecondaryColor, applied.supportsSecondaryColor)
        assertEquals(customPreset.defaultVariantEnabled, applied.variantEnabled)
        assertEquals(customPreset.variantLabel, applied.variantLabel)

        val edited = applied.copy(
            paramC = 0.88f,
            secondaryColorHex = 0xFFFF3366L,
            variantEnabled = !applied.variantEnabled
        )
        vm.updateEffect(edited)

        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        val decodedFx = decoded.findClip("fx_cust_clip")!!.effects.last()
        assertEquals(0.88f, decodedFx.paramC, 0.001f)
        assertEquals(0xFFFF3366L, decodedFx.secondaryColorHex)
        assertEquals(edited.variantEnabled, decodedFx.variantEnabled)
    }

    @Test
    fun testBeatMarkersPlacementTogglePulseAndRemoval() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "beat_clip",
            trackId = "",
            title = "Dance Cut",
            startTimeMs = 500L,
            durationMs = 4000L
        )
        vm.addClip(clip)
        vm.selectClip("beat_clip")

        // Marker-only placement adds beat marker without creating SCALE keyframes
        vm.seek(1500L)
        vm.addBeatAtPlayheadForSelectedClip(withPulse = false)
        val afterMarkerOnly = vm.currentProject.value.findClip("beat_clip")!!
        assertEquals(listOf(1000L), afterMarkerOnly.beatMarkersMs)
        assertFalse(afterMarkerOnly.keyframeTracks.containsKey(AnimatableProperty.SCALE))

        // Marker + pulse adds both marker and SCALE keyframe
        vm.seek(2500L)
        vm.addBeatAtPlayheadForSelectedClip(withPulse = true)
        val afterPulse = vm.currentProject.value.findClip("beat_clip")!!
        assertEquals(listOf(1000L, 2000L), afterPulse.beatMarkersMs)
        assertTrue(afterPulse.keyframeTracks[AnimatableProperty.SCALE]?.keyframes?.isNotEmpty() == true)

        // Removing a single marker preserves others
        vm.removeBeatMarkerForSelectedClip(1000L)
        val afterSingleRemove = vm.currentProject.value.findClip("beat_clip")!!
        assertEquals(listOf(2000L), afterSingleRemove.beatMarkersMs)

        // Auto-generate BPM markers populates grid & persists via ProjectJsonCodec
        vm.autoGenerateBeatsForSelectedClip(120, withPulse = false)
        val afterGrid = vm.currentProject.value.findClip("beat_clip")!!
        assertTrue(afterGrid.beatMarkersMs.size >= 6)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(
            com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        )!!
        assertEquals(afterGrid.beatMarkersMs, decoded.findClip("beat_clip")!!.beatMarkersMs)
    }

    @Test
    fun testAllAiFeaturesRouteThroughGeminiAiVideoToolsManager() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowMainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        val calls = mutableListOf<String>()

        val spyAiManager = object : com.kidgamer0022.supernova.engine.AiVideoToolsManager() {
            override suspend fun removeBackgroundAndGenerateMask(
                clipTitle: String,
                targetSubject: String,
                cutoutMode: String,
                frameBitmap: android.graphics.Bitmap?
            ): com.kidgamer0022.supernova.engine.AiCutoutResult {
                calls += "cutout:$targetSubject"
                return com.kidgamer0022.supernova.engine.AiCutoutResult(
                    mask = MaskConfig(name = "Gemini Cutout", shapeType = MaskShapeType.FREEFORM_POLYGON),
                    subjectLabel = targetSubject,
                    auraColorHex = 0xFF00E5FF,
                    confidence = 0.95f
                )
            }

            override suspend fun generateAiColorGrade(
                clipTitle: String,
                desiredMood: String,
                frameBitmap: android.graphics.Bitmap?
            ): ColorGradingSettings {
                calls += "color:$desiredMood"
                return ColorGradingSettings(contrast = 1.35f, saturation = 1.2f)
            }

            override suspend fun generateKineticCaptions(
                sceneDescription: String,
                styleTheme: String,
                frameBitmap: android.graphics.Bitmap?,
                languageName: String
            ): List<com.kidgamer0022.supernova.engine.AiCaptionItem> {
                calls += "captions:$styleTheme"
                return listOf(
                    com.kidgamer0022.supernova.engine.AiCaptionItem("GEMINI TEST", 0L, 1200L, 0xFF00E5FF, true)
                )
            }

            override suspend fun generateKineticCaptionsFromAudio(
                audioBytes: ByteArray,
                mimeType: String,
                styleTheme: String,
                languageName: String,
                clipTitleHint: String
            ): List<com.kidgamer0022.supernova.engine.AiCaptionItem> {
                calls += "audio_captions:$styleTheme:$mimeType"
                return listOf(
                    com.kidgamer0022.supernova.engine.AiCaptionItem("SPOKEN AUDIO", 0L, 1400L, 0xFFFFB020, true)
                )
            }

            override suspend fun generateCloudDepthPass(
                clipTitle: String,
                focusSubject: String,
                frameBitmap: android.graphics.Bitmap?
            ): com.kidgamer0022.supernova.engine.AiDepthCloudResult {
                calls += "depth:$clipTitle"
                return com.kidgamer0022.supernova.engine.AiDepthCloudResult(
                    depthMask = MaskConfig(name = "Gemini Depth", shapeType = MaskShapeType.ELLIPSE),
                    depthEffect = com.kidgamer0022.supernova.model.VideoEffect(type = com.kidgamer0022.supernova.model.EffectType.GLOW),
                    parallaxScale = 1.08f,
                    summary = "Gemini depth applied"
                )
            }

            override suspend fun generateHdUpscaleProfile(
                clipTitle: String,
                targetResolutionLabel: String,
                frameBitmap: android.graphics.Bitmap?
            ): com.kidgamer0022.supernova.engine.AiUpscaleProfile {
                calls += "upscale:$targetResolutionLabel"
                return com.kidgamer0022.supernova.engine.AiUpscaleProfile(1.15f, 1.1f, "Gemini clarity boosted")
            }
        }

        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo, aiToolsManager = spyAiManager)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "ai_clip",
            trackId = "",
            title = "Action Shot",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 3000L
        )
        vm.addClip(clip)
        vm.selectClip("ai_clip")

        fun awaitCalls(expectedCount: Int) {
            val deadline = System.currentTimeMillis() + 3000L
            while ((calls.size < expectedCount || vm.isAiProcessing.value) && System.currentTimeMillis() < deadline) {
                shadowMainLooper.idle()
                Thread.sleep(15)
            }
            shadowMainLooper.idle()
        }

        vm.applyQuickRemoveBg(app); awaitCalls(1)
        vm.applyCloudDepthPass(app); awaitCalls(2)
        vm.applyAiUpscale(com.kidgamer0022.supernova.model.ExportResolution.UHD_4K, app); awaitCalls(3)
        vm.applyAiCutout("ai_clip", "Runner", "Transparent", 10f, 0f, app); awaitCalls(4)
        vm.applyAiColorGrade("ai_clip", "Moody Teal", app); awaitCalls(5)
        vm.applyAiCaptions("Street Run", "Impact", app); awaitCalls(6)

        val wavFile = java.io.File(app.cacheDir, "ai_audio_caption_test.wav").apply {
            writeBytes(ByteArray(512) { i -> (i and 0xFF).toByte() })
        }
        val audioClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "ai_audio_clip",
            trackId = "",
            title = "Voice Track",
            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
            mediaUri = android.net.Uri.fromFile(wavFile).toString(),
            startTimeMs = 0L,
            durationMs = 3000L
        )
        vm.addClip(audioClip)
        vm.selectClip("ai_audio_clip")
        vm.autoCaptionFromAudioTracks("Bold", app); awaitCalls(7)

        assertTrue(calls.any { it.startsWith("cutout:") })
        assertTrue(calls.contains("depth:Action Shot"))
        assertTrue(calls.contains("upscale:${com.kidgamer0022.supernova.model.ExportResolution.UHD_4K.label}"))
        assertTrue(calls.contains("cutout:Runner"))
        assertTrue(calls.contains("color:Moody Teal"))
        assertTrue(calls.contains("captions:Impact"))
        assertTrue(calls.any { it.startsWith("audio_captions:Bold:") })
    }

    @Test
    fun testCustomThemeCreationContrastPersistenceAndDeletion() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        app.getSharedPreferences("motioncut_theme_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        com.kidgamer0022.supernova.ui.theme.ThemeManager.initialize(app, forceReload = true)

        val neonCustom = com.kidgamer0022.supernova.ui.theme.CustomThemeDefinition(
            id = "custom_neon_test",
            name = "Cyber Neon",
            isLight = false,
            backgroundHex = 0xFF080B12,
            surfaceHex = 0xFF121826,
            accentPrimaryHex = 0xFF00E5FF,
            accentSecondaryHex = 0xFFA855F7,
            accentTertiaryHex = 0xFFFFB020
        )
        com.kidgamer0022.supernova.ui.theme.ThemeManager.saveCustomTheme(neonCustom, applyImmediately = true, context = app)

        assertEquals("custom_neon_test", com.kidgamer0022.supernova.ui.theme.ThemeManager.activeCustomThemeId.value)
        assertEquals("Cyber Neon", com.kidgamer0022.supernova.ui.theme.ThemeManager.activeThemeName.value)
        val neonPalette = com.kidgamer0022.supernova.ui.theme.ThemeManager.activePalette.value
        assertFalse(neonPalette.isLight)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF00E5FF), neonPalette.accentPrimary)
        // Bright cyan accent requires dark foreground text for contrast
        assertEquals(androidx.compose.ui.graphics.Color(0xFF0A0F18), neonPalette.onAccentPrimary)

        val paperCustom = com.kidgamer0022.supernova.ui.theme.CustomThemeDefinition(
            id = "custom_paper_test",
            name = "Editorial Paper",
            isLight = true,
            backgroundHex = 0xFFF4F6FA,
            surfaceHex = 0xFFFFFFFF,
            accentPrimaryHex = 0xFF1E293B,
            accentSecondaryHex = 0xFF4F46E5,
            accentTertiaryHex = 0xFFD97706
        )
        com.kidgamer0022.supernova.ui.theme.ThemeManager.saveCustomTheme(paperCustom, applyImmediately = true, context = app)
        assertTrue(com.kidgamer0022.supernova.ui.theme.ThemeManager.activePalette.value.isLight)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFFFF), com.kidgamer0022.supernova.ui.theme.ThemeManager.activePalette.value.onAccentPrimary)

        // Force reload from SharedPreferences
        com.kidgamer0022.supernova.ui.theme.ThemeManager.initialize(app, forceReload = true)
        assertEquals(2, com.kidgamer0022.supernova.ui.theme.ThemeManager.customThemes.value.size)
        assertEquals("custom_paper_test", com.kidgamer0022.supernova.ui.theme.ThemeManager.activeCustomThemeId.value)
        assertEquals("Editorial Paper", com.kidgamer0022.supernova.ui.theme.ThemeManager.activeThemeName.value)

        // Switching to built-in clears custom selection
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setTheme(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MONOCHROME, app)
        assertNull(com.kidgamer0022.supernova.ui.theme.ThemeManager.activeCustomThemeId.value)
        assertEquals(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MONOCHROME.displayName, com.kidgamer0022.supernova.ui.theme.ThemeManager.activeThemeName.value)

        // Re-select then delete custom theme falls back to built-in preset
        assertTrue(com.kidgamer0022.supernova.ui.theme.ThemeManager.selectCustomTheme("custom_neon_test", app))
        com.kidgamer0022.supernova.ui.theme.ThemeManager.deleteCustomTheme("custom_neon_test", app)
        assertNull(com.kidgamer0022.supernova.ui.theme.ThemeManager.activeCustomThemeId.value)
        assertEquals(1, com.kidgamer0022.supernova.ui.theme.ThemeManager.customThemes.value.size)

        // Clean up
        com.kidgamer0022.supernova.ui.theme.ThemeManager.deleteCustomTheme("custom_paper_test", app)
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setTheme(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MONOCHROME, app)
    }

    @Test
    fun testStudioSettingsPersistenceViewModelSyncAndCacheClear() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        app.getSharedPreferences("motioncut_studio_settings", Context.MODE_PRIVATE).edit().clear().commit()
        com.kidgamer0022.supernova.data.StudioSettingsManager.initialize(app, forceReload = true)

        com.kidgamer0022.supernova.data.StudioSettingsManager.updateSettings(app) {
            it.copy(
                defaultAspectRatio = com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9,
                defaultFrameRate = com.kidgamer0022.supernova.model.FrameRate.FPS_24,
                defaultExportResolution = com.kidgamer0022.supernova.model.ExportResolution.UHD_4K,
                defaultMagneticSnap = false,
                defaultHardwareAcceleration = false,
                defaultPreviewScale = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.QUARTER,
                defaultUseProxies = true,
                defaultClipDurationMs = 6000L
            )
        }

        // Verify persistence roundtrip
        com.kidgamer0022.supernova.data.StudioSettingsManager.initialize(app, forceReload = true)
        val loaded = com.kidgamer0022.supernova.data.StudioSettingsManager.settings.value
        assertEquals(com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9, loaded.defaultAspectRatio)
        assertEquals(com.kidgamer0022.supernova.model.FrameRate.FPS_24, loaded.defaultFrameRate)
        assertEquals(com.kidgamer0022.supernova.model.ExportResolution.UHD_4K, loaded.defaultExportResolution)
        assertFalse(loaded.defaultMagneticSnap)
        assertFalse(loaded.defaultHardwareAcceleration)
        assertEquals(com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.QUARTER, loaded.defaultPreviewScale)
        assertTrue(loaded.defaultUseProxies)
        assertEquals(6000L, loaded.defaultClipDurationMs)

        // Verify EditorViewModel inherits StudioSettingsManager defaults
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        assertFalse(vm.isMagneticSnapEnabled.value)
        assertFalse(vm.hardwareAccelerationEnabled.value)
        assertEquals(com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.QUARTER, vm.previewRenderScale.value)
        assertTrue(vm.useProxies.value)

        vm.createProject("Studio Defaults Test")
        assertEquals(com.kidgamer0022.supernova.model.AspectRatio.LANDSCAPE_16_9, vm.currentProject.value.aspectRatio)
        assertEquals(com.kidgamer0022.supernova.model.FrameRate.FPS_24, vm.currentProject.value.frameRate)
        assertEquals(com.kidgamer0022.supernova.model.ExportResolution.UHD_4K, vm.currentProject.value.resolution)

        vm.createQuickLightClip()
        val addedLight = vm.currentProject.value.tracks.flatMap { it.clips }
            .firstOrNull { it.type == com.kidgamer0022.supernova.model.ClipType.LIGHT }
        assertNotNull(addedLight)
        assertEquals(6000L, addedLight!!.durationMs)

        // Verify cache stats & cleanup
        val proxyDir = java.io.File(app.cacheDir, "proxies").apply { mkdirs() }
        val dummyProxy = java.io.File(proxyDir, "proxy_720_test.jpg")
        dummyProxy.writeBytes(ByteArray(4096) { 1 })
        val beforeStats = com.kidgamer0022.supernova.data.StudioSettingsManager.computeCacheStats(app)
        assertTrue(beforeStats.proxyFileCount >= 1)
        assertTrue(beforeStats.proxyCacheBytes >= 4096L)

        com.kidgamer0022.supernova.data.StudioSettingsManager.clearCaches(app)
        val afterStats = com.kidgamer0022.supernova.data.StudioSettingsManager.computeCacheStats(app)
        assertEquals(0, afterStats.proxyFileCount)
        assertEquals(0L, afterStats.proxyCacheBytes)

        // Restore default settings
        com.kidgamer0022.supernova.data.StudioSettingsManager.resetToDefaults(app)
        assertTrue(com.kidgamer0022.supernova.data.StudioSettingsManager.settings.value.defaultMagneticSnap)
        assertTrue(com.kidgamer0022.supernova.data.StudioSettingsManager.settings.value.defaultHardwareAcceleration)
    }

    @Test
    fun testCsv2400EffectsLoadedDistinctEditableAndRoundtrippable() {
        val all = com.kidgamer0022.supernova.data.EffectCatalog.allPresets
        val csvPresets = all.filter { it.id.startsWith("csv_fx_") }
        assertEquals("Expected all 2,400 CSV presets loaded", 2400, csvPresets.size)
        assertTrue("Expected total presets >= 2468, got ${all.size}", all.size >= 2468)
        assertEquals("All preset IDs must be unique", all.size, all.map { it.id }.distinct().size)
        assertEquals("All preset names must be unique", all.size, all.map { it.name }.distinct().size)

        val csvCategories = listOf(
            "Color & Grading", "Light & Glow", "Blur & Focus", "Distortion",
            "Glitch & Digital", "Particles", "Film & Texture", "Motion Graphics",
            "Transitions", "3D & Depth", "Typography", "Mask & Matte",
            "Backgrounds", "Stylized Looks", "Nature & Weather", "Sci-Fi & Space",
            "Retro & Analog", "Camera & Movement", "Lens & Optical", "Compositing",
            "Audio-Reactive", "Portrait & Subject", "UI & Overlay", "Finishing & Export Looks"
        )
        csvCategories.forEach { cat ->
            assertTrue("Missing CSV category $cat", com.kidgamer0022.supernova.data.EffectCatalog.categories.contains(cat))
            assertTrue(
                "Expected >= 100 effects in $cat, got ${com.kidgamer0022.supernova.data.EffectCatalog.countForCategory(cat)}",
                com.kidgamer0022.supernova.data.EffectCatalog.countForCategory(cat) >= 100
            )
        }

        // Verify distinct treatment parameters
        val subtleTeal = com.kidgamer0022.supernova.data.EffectCatalog.findById("csv_fx_1")!!
        val intenseTeal = com.kidgamer0022.supernova.data.EffectCatalog.findById("csv_fx_2")!!
        assertEquals("Subtle Teal-Orange Grade", subtleTeal.name)
        assertEquals("Intense Teal-Orange Grade", intenseTeal.name)
        assertTrue(intenseTeal.defaultIntensity > subtleTeal.defaultIntensity)

        val warmBloom = com.kidgamer0022.supernova.data.EffectCatalog.findById("csv_fx_108")!!
        val coolBloom = com.kidgamer0022.supernova.data.EffectCatalog.findById("csv_fx_109")!!
        assertTrue(warmBloom.defaultColorHex != coolBloom.defaultColorHex)

        // Apply, customize, and JSON roundtrip CSV presets
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "csv_fx_test_clip",
            trackId = "",
            title = "CSV FX Clip",
            startTimeMs = 0L,
            durationMs = 4000L
        )
        vm.addClip(clip)
        vm.selectClip("csv_fx_test_clip")
        vm.addEffectPreset(subtleTeal)
        vm.addEffectPreset(com.kidgamer0022.supernova.data.EffectCatalog.findById("csv_fx_1501")!!) // Sci-Fi & Space
        vm.addEffectPreset(com.kidgamer0022.supernova.data.EffectCatalog.findById("csv_fx_2001")!!) // Audio-Reactive

        val updatedClip = vm.currentProject.value.findClip("csv_fx_test_clip")!!
        assertEquals(3, updatedClip.effects.size)
        val firstFx = updatedClip.effects.first()
        vm.updateEffect(firstFx.copy(intensity = 0.77f, speed = 1.6f, colorHex = 0xFFFF8800L))

        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        val decodedEffects = decoded.findClip("csv_fx_test_clip")!!.effects
        assertEquals(3, decodedEffects.size)
        assertEquals("csv_fx_1", decodedEffects[0].presetId)
        assertEquals(0.77f, decodedEffects[0].intensity, 0.001f)
        assertEquals(1.6f, decodedEffects[0].speed, 0.001f)
        assertEquals(0xFFFF8800L, decodedEffects[0].colorHex)
        assertEquals("Sci-Fi & Space", decodedEffects[1].effectiveCategory)
        assertEquals("Audio-Reactive", decodedEffects[2].effectiveCategory)
    }

    @Test
    fun testFirstAttemptMediaVideoAudioImportAndCloudMergeProtection() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()

        // 1. Editing from initial empty draft promotes it immediately on first import and keeps clip
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        vm.openAddLayerOnTab(com.kidgamer0022.supernova.ui.components.AddLayerTab.MEDIA)

        val videoClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "imp_vid_1",
            trackId = "",
            title = "intro_clip.mp4",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            mediaUri = "file:///tmp/intro_clip.mp4",
            startTimeMs = 0L,
            durationMs = 14_000L
        )
        val imageOverlay = com.kidgamer0022.supernova.model.ClipItem(
            id = "imp_img_1",
            trackId = "",
            title = "logo_overlay.png",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            mediaUri = "file:///data/user/0/com.kidgamer0022.supernova/files/imported_media/images/123_logo.png",
            colorHex = 0x00000000L,
            startTimeMs = 0L,
            durationMs = 5_000L
        )
        val audioClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "imp_aud_1",
            trackId = "",
            title = "bg_track",
            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
            mediaUri = "file:///tmp/bg_track.m4a",
            startTimeMs = 0L,
            durationMs = 16_000L
        )

        // Batch confirm adds all 3 clips atomically on the very first call and closes dialog
        vm.onAddLayerClipsConfirmed(listOf(videoClip, imageOverlay, audioClip))
        assertFalse(vm.showAddLayerDialog.value)

        val projAfterImport = vm.currentProject.value
        assertTrue(projAfterImport.id != "__empty_draft__")
        assertNotNull("Video must exist on first import", projAfterImport.findClip("imp_vid_1"))
        assertNotNull("Image overlay must exist on first import", projAfterImport.findClip("imp_img_1"))
        assertNotNull("Audio clip must exist on first import", projAfterImport.findClip("imp_aud_1"))
        assertEquals(com.kidgamer0022.supernova.model.TrackType.OVERLAY, projAfterImport.tracks.find { it.clips.any { c -> c.id == "imp_img_1" } }?.type)
        assertEquals(com.kidgamer0022.supernova.model.TrackType.AUDIO, projAfterImport.tracks.find { it.clips.any { c -> c.id == "imp_aud_1" } }?.type)

        // PlaybackEngine duration must immediately reflect 16_000L so seeking beyond 10s works on 1st import
        assertEquals(16_000L, projAfterImport.durationMs)
        vm.playbackEngine.seek(15_500L)
        assertEquals(15_500L, vm.playbackEngine.currentTimeMs.value)

        // 2. Simulate Firestore echoing a stale empty snapshot within 500ms (or +500ms server clock skew)
        val staleEmptyCloudSnapshot = projAfterImport.copy(
            tracks = listOf(com.kidgamer0022.supernova.model.Track(name = "Main Video", type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO, clips = emptyList())),
            updatedAt = projAfterImport.updatedAt + 450L
        )
        val toUpload = repo.mergeFromCloud(listOf(ProjectMappers.toEntity(staleEmptyCloudSnapshot)))
        assertTrue("Local dirty project with imported clips must be queued for upload", toUpload.any { it.id == projAfterImport.id })
        assertNotNull("First-import video must NOT be wiped by cloud echo", repo.currentProject.value.findClip("imp_vid_1"))
        assertNotNull("First-import image must NOT be wiped by cloud echo", repo.currentProject.value.findClip("imp_img_1"))
        assertNotNull("First-import audio must NOT be wiped by cloud echo", repo.currentProject.value.findClip("imp_aud_1"))

        // 3. Verify DeviceMediaScanner materialization & RenderFramePlan GL attach update
        val dummyPng = java.io.File(app.cacheDir, "sample_import_test.png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        }
        val fileUri = android.net.Uri.fromFile(dummyPng)
        val materialized = com.kidgamer0022.supernova.data.DeviceMediaScanner.materializeUriToAppStorage(app, fileUri, "images")
        assertEquals(fileUri, materialized)

        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()
        val planBeforeGl = pipeline.buildFramePlan(repo.currentProject.value, 1000L)
        assertTrue(planBeforeGl.layers.none { it.isRenderableByGlBasePass })
        pipeline.markGlSurfaceState(true)
        val planAfterGl = pipeline.buildFramePlan(repo.currentProject.value, 1000L)
        assertTrue(planAfterGl.layers.any { it.isRenderableByGlBasePass })
        assertEquals(com.kidgamer0022.supernova.engine.gpu.HardwareBackend.GLES20_GPU, pipeline.telemetry.value.backend)
    }

    @Test
    fun testNovaCutBrandingResourcesAndPersistentOnboardingPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. App name and launcher resources point to Supernova assets
        assertEquals("Supernova - video editor", context.getString(R.string.app_name))
        assertNotNull(context.getDrawable(R.drawable.novacut_app_icon))
        assertNotNull(context.getDrawable(R.drawable.supernova_launcher_fg))
        assertNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
        assertNotNull(context.getDrawable(R.drawable.ic_launcher_background))

        // 2. OnboardingPrefs shows sign-up & mode preference only once on first launch
        com.kidgamer0022.supernova.ui.auth.OnboardingPrefs.reset(context)
        assertFalse("Fresh install must show sign-up screen initially", com.kidgamer0022.supernova.ui.auth.OnboardingPrefs.hasSeenSignUp(context))
        assertFalse("Fresh install must prompt for UI mode preference initially", com.kidgamer0022.supernova.ui.auth.OnboardingPrefs.hasChosenUiMode(context))

        com.kidgamer0022.supernova.ui.auth.OnboardingPrefs.markSignUpSeen(context)
        com.kidgamer0022.supernova.ui.auth.OnboardingPrefs.markUiModeChosen(context)
        assertTrue("Subsequent launches must skip sign-up screen after completion or skip", com.kidgamer0022.supernova.ui.auth.OnboardingPrefs.hasSeenSignUp(context))
        assertTrue("Subsequent launches must skip mode preference screen once chosen", com.kidgamer0022.supernova.ui.auth.OnboardingPrefs.hasChosenUiMode(context))

        // Re-reading from SharedPreferences directly confirms disk persistence
        val rawPrefs = context.getSharedPreferences("novacut_onboarding_prefs", Context.MODE_PRIVATE)
        assertTrue(rawPrefs.getBoolean("has_seen_signup_screen", false))
        assertTrue(rawPrefs.getBoolean("has_chosen_ui_mode", false))
    }

    @Test
    fun testCredentialManagerFallbackErrorClassification() {
        assertTrue(
            com.kidgamer0022.supernova.ui.auth.isCredentialManagerConfigOrBlockedError(
                androidx.credentials.exceptions.NoCredentialException("No credentials available")
            )
        )
        assertTrue(
            com.kidgamer0022.supernova.ui.auth.isCredentialManagerConfigOrBlockedError(
                androidx.credentials.exceptions.GetCredentialCancellationException("[16] Caller has been temporarily blocked due to too many canceled sign-in prompts")
            )
        )
        assertTrue(
            com.kidgamer0022.supernova.ui.auth.isCredentialManagerConfigOrBlockedError(
                androidx.credentials.exceptions.GetCredentialCancellationException("[28444] Developer console is not set up correctly")
            )
        )
        assertFalse(
            com.kidgamer0022.supernova.ui.auth.isCredentialManagerConfigOrBlockedError(
                androidx.credentials.exceptions.GetCredentialCancellationException("activity is cancelled by the user.")
            )
        )

        val mismatchMsg = com.kidgamer0022.supernova.ui.auth.formatCertificateHashErrorMessage(
            rawError = "There was an error while trying to get your package certificate hash.",
            installedSha1 = "11:22:33:44"
        )
        assertTrue(mismatchMsg.contains("DEBUG_KEYSTORE_BASE64"))
        assertTrue(mismatchMsg.contains("11:22:33:44"))

        val matchingMsg = com.kidgamer0022.supernova.ui.auth.formatCertificateHashErrorMessage(
            rawError = "There was an error while trying to get your package certificate hash.",
            installedSha1 = com.kidgamer0022.supernova.ui.auth.EXPECTED_FIREBASE_SHA1_COLON
        )
        assertTrue(matchingMsg.contains("Installed APK SHA-1 matches"))
    }

    @Test
    fun testGifDecoderAndExtensionlessMediaSniffingAndTexturePool() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.kidgamer0022.supernova.engine.GifFrameDecoder.clearCache()
        com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.clearAll()

        // 2x2 2-frame GIF89a: Frame 0 = Red (#FF0000, 10cs = 100ms), Frame 1 = Blue (#0000FF, 20cs = 200ms)
        val gifBytes = byteArrayOf(
            // Header GIF89a
            0x47, 0x49, 0x46, 0x38, 0x39, 0x61,
            // Logical Screen Descriptor: 2x2, GCT flag=1, 4 colors
            0x02, 0x00, 0x02, 0x00, 0x91.toByte(), 0x00, 0x00,
            // Global Color Table (4 entries * 3 bytes): Black, Red, Blue, White
            0x00, 0x00, 0x00,
            0xFF.toByte(), 0x00, 0x00,
            0x00, 0x00, 0xFF.toByte(),
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            // GCE Frame 0: delay = 10cs (100ms)
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x0A, 0x00, 0x00, 0x00,
            // Image Descriptor Frame 0: 0,0 2x2
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            // LZW minCodeSize=2 + 4x color index 1
            0x02, 0x02, 0x8C.toByte(), 0x53, 0x00,
            // GCE Frame 1: delay = 20cs (200ms)
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x14, 0x00, 0x00, 0x00,
            // Image Descriptor Frame 1: 0,0 2x2
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            // LZW minCodeSize=2 + 4x color index 2
            0x02, 0x02, 0x94.toByte(), 0x55, 0x00,
            // GIF Trailer
            0x3B
        )

        // 1. Metadata & full frame decoding
        val meta = com.kidgamer0022.supernova.engine.GifFrameDecoder.parseMetadata(gifBytes)
        assertNotNull(meta)
        assertEquals(2, meta!!.width)
        assertEquals(2, meta.height)
        assertEquals(2, meta.frameCount)
        assertEquals(300L, meta.totalDurationMs)

        val seq = com.kidgamer0022.supernova.engine.GifFrameDecoder.decodeSequence(gifBytes, maxEdgePx = 1080)
        assertNotNull(seq)
        assertEquals(2, seq!!.frames.size)
        assertEquals(android.graphics.Color.RED, seq.frameAt(20L)!!.getPixel(0, 0))
        assertEquals(android.graphics.Color.BLUE, seq.frameAt(150L)!!.getPixel(0, 0))
        // Looping wrap-around past 300ms
        assertEquals(android.graphics.Color.RED, seq.frameAt(320L)!!.getPixel(0, 0))

        // 2. Magic-byte sniffing for extensionless GIF & MP4 files
        val extensionlessGif = java.io.File(context.cacheDir, "mystery_anim_upload").apply {
            writeBytes(gifBytes)
        }
        val mysteryGifUri = android.net.Uri.fromFile(extensionlessGif)
        assertTrue(com.kidgamer0022.supernova.data.DeviceMediaScanner.isGifUri(context, mysteryGifUri.toString()))
        assertFalse(com.kidgamer0022.supernova.data.DeviceMediaScanner.isVideoUri(context, mysteryGifUri.toString(), isVideoHint = false))
        assertEquals(300L, com.kidgamer0022.supernova.data.DeviceMediaScanner.readGifDurationMs(context, mysteryGifUri))

        val extensionlessMp4 = java.io.File(context.cacheDir, "mystery_video_upload").apply {
            writeBytes(
                byteArrayOf(
                    0x00, 0x00, 0x00, 0x18,
                    'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
                    'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
                    0x00, 0x00, 0x02, 0x00
                )
            )
        }
        val mysteryMp4Uri = android.net.Uri.fromFile(extensionlessMp4)
        assertTrue(com.kidgamer0022.supernova.data.DeviceMediaScanner.isVideoUri(context, mysteryMp4Uri.toString(), isVideoHint = false))
        assertFalse(com.kidgamer0022.supernova.data.DeviceMediaScanner.isGifUri(context, mysteryMp4Uri.toString()))

        // 3. GpuTexturePool multi-frame GIF caching & non-poisoning fallback lookup
        val gifFile = java.io.File(context.filesDir, "sample_anim.gif").apply {
            writeBytes(gifBytes)
        }
        val gifUriStr = android.net.Uri.fromFile(gifFile).toString()
        val f0 = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.decodeOrFetchPreviewFrame(
            context = context,
            uriString = gifUriStr,
            isVideoHint = false,
            sourceTimeMs = 20L,
            previewScale = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.FULL
        )
        assertNotNull(f0)
        assertEquals(android.graphics.Color.RED, f0!!.getPixel(0, 0))

        // Since f0 cached the decoded GIF sequence, asking for 132ms immediately returns frame 1 (BLUE) with zero lag
        val immediateF1 = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.getBestCachedPreviewFrame(
            uriString = gifUriStr,
            timeBucketMs = 132L,
            maxEdgePx = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.FULL.maxEdgePx,
            sourceTimeMs = 132L
        )
        assertNotNull(immediateF1)
        assertEquals(132L, immediateF1!!.first)
        assertEquals(android.graphics.Color.BLUE, immediateF1.second.getPixel(0, 0))

        val f1 = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.decodeOrFetchPreviewFrame(
            context = context,
            uriString = gifUriStr,
            isVideoHint = false,
            sourceTimeMs = 150L,
            previewScale = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.FULL
        )
        assertNotNull(f1)
        assertEquals(android.graphics.Color.BLUE, f1!!.getPixel(0, 0))

        val exactF1 = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.getBestCachedPreviewFrame(
            uriString = gifUriStr,
            timeBucketMs = 100L,
            maxEdgePx = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.FULL.maxEdgePx,
            sourceTimeMs = 150L
        )
        assertNotNull(exactF1)
        assertEquals(100L, exactF1!!.first)
        assertEquals(android.graphics.Color.BLUE, exactF1.second.getPixel(0, 0))
    }

    @Test
    fun testHighFpsGifAndVideoMetadataFrameRates() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.kidgamer0022.supernova.engine.GifFrameDecoder.clearCache()
        com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.clearAll()

        // 50fps GIF (delayCs = 2 -> 20ms per frame) & 60fps GIF (delayCs = 1 -> 16ms per frame)
        val fast50FpsGifBytes = byteArrayOf(
            0x47, 0x49, 0x46, 0x38, 0x39, 0x61,
            0x02, 0x00, 0x02, 0x00, 0x91.toByte(), 0x00, 0x00,
            0x00, 0x00, 0x00,
            0xFF.toByte(), 0x00, 0x00,
            0x00, 0x00, 0xFF.toByte(),
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            // Frame 0: 2cs (20ms)
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x02, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            0x02, 0x02, 0x8C.toByte(), 0x53, 0x00,
            // Frame 1: 2cs (20ms)
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x02, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            0x02, 0x02, 0x94.toByte(), 0x55, 0x00,
            0x3B
        )

        val fastMeta = com.kidgamer0022.supernova.engine.GifFrameDecoder.parseMetadata(fast50FpsGifBytes)
        assertNotNull(fastMeta)
        assertEquals(20L, fastMeta!!.minFrameDelayMs)
        assertEquals(50f, fastMeta.maxFps, 0.5f)
        assertEquals(20L, fastMeta.frameIntervalMs)

        val fastGifFile = java.io.File(context.filesDir, "fast_50fps.gif").apply {
            writeBytes(fast50FpsGifBytes)
        }
        val fastUri = android.net.Uri.fromFile(fastGifFile).toString()
        val detectedFps = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.getClipMaxFps(context, fastUri, isVideoHint = false)
        assertEquals(50f, detectedFps, 0.5f)
        assertEquals(20L, com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.getClipFrameIntervalMs(context, fastUri, isVideoHint = false))

        // Decode once -> full sequence must remain cached & serve 20ms-cadence frames synchronously
        val f0 = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.decodeOrFetchPreviewFrame(
            context = context,
            uriString = fastUri,
            isVideoHint = false,
            sourceTimeMs = 5L,
            previewScale = com.kidgamer0022.supernova.engine.gpu.PreviewRenderScale.FULL
        )
        assertEquals(android.graphics.Color.RED, f0!!.getPixel(0, 0))
        val f1Sync = com.kidgamer0022.supernova.engine.GifFrameDecoder.getCachedFrameAt(fastUri, 1080, 25L)
        assertEquals(android.graphics.Color.BLUE, f1Sync!!.getPixel(0, 0))

        // Verify VideoMetadataInfo calculates native intervals up to 120fps without 15fps clamping
        val vid30 = com.kidgamer0022.supernova.engine.gpu.VideoMetadataInfo(1920, 1080, 0, 5000L, 30f)
        val vid60 = com.kidgamer0022.supernova.engine.gpu.VideoMetadataInfo(1920, 1080, 0, 5000L, 60f)
        val vid120 = com.kidgamer0022.supernova.engine.gpu.VideoMetadataInfo(1920, 1080, 0, 5000L, 120f)
        assertEquals(33L, vid30.frameIntervalMs)
        assertEquals(17L, vid60.frameIntervalMs)
        assertEquals(8L, vid120.frameIntervalMs)

        // Verify PlaybackEngine supports stepping at native clip max FPS (120fps = 8ms step)
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        val engine = com.kidgamer0022.supernova.engine.PlaybackEngine(scope)
        engine.setDuration(5000L)
        engine.setTargetFps(120)
        engine.stepFrame(forward = true, fps = 120)
        assertEquals(8L, engine.currentTimeMs.value)
        engine.release()
    }

    @Test
    fun testPipelineTelemetryThrottlingOesTrackingAndAsyncAudioSync() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()

        // Backend transitions emit immediately
        assertEquals(com.kidgamer0022.supernova.engine.gpu.HardwareBackend.RENDER_NODE_HW, pipeline.backend.value)
        pipeline.markGlSurfaceState(true)
        assertEquals(com.kidgamer0022.supernova.engine.gpu.HardwareBackend.GLES20_GPU, pipeline.backend.value)
        assertEquals(com.kidgamer0022.supernova.engine.gpu.HardwareBackend.GLES20_GPU, pipeline.telemetry.value.backend)

        // Rapid reportGpuFrameDrawn ticks must throttle telemetry StateFlow updates (avoiding 60fps UI storms)
        pipeline.reportGpuFrameDrawn(1.2f)
        val firstSnapshot = pipeline.telemetry.value
        pipeline.reportGpuFrameDrawn(4.8f)
        assertEquals(firstSnapshot, pipeline.telemetry.value)

        // OES active & failed tracking
        val testVidUri = "file:///tmp/oes_test_60fps.mp4"
        assertFalse(pipeline.isOesActive(testVidUri))
        assertFalse(pipeline.isOesFailed(testVidUri))
        pipeline.markOesActive(testVidUri, true)
        assertTrue(pipeline.isOesActive(testVidUri))
        pipeline.markOesFailed(testVidUri)
        assertTrue(pipeline.isOesFailed(testVidUri))
        assertFalse(pipeline.isOesActive(testVidUri))

        // TimelineAudioPlayer async sync & clean shutdown never throw or block
        val repo = ProjectRepository(seedSampleProjects = true)
        val audioPlayer = com.kidgamer0022.supernova.engine.TimelineAudioPlayer(context)
        audioPlayer.syncAsync(repo.currentProject.value, isPlaying = false, currentTimeMs = 0L, globalSpeed = 1f)
        audioPlayer.syncAsync(repo.currentProject.value, isPlaying = true, currentTimeMs = 150L, globalSpeed = 1.25f)
        audioPlayer.shutdown()

        // Downscaled GIF scratch-bitmap path preserves exact dimensions & colors
        val gif4x4Bytes = byteArrayOf(
            0x47, 0x49, 0x46, 0x38, 0x39, 0x61,
            0x04, 0x00, 0x04, 0x00, 0x91.toByte(), 0x00, 0x00,
            0x00, 0x00, 0x00,
            0x00, 0xFF.toByte(), 0x00,
            0xFF.toByte(), 0x00, 0xFF.toByte(),
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            // GCE Frame 0: 1cs (16ms = 60fps)
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x01, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            0x02, 0x02, 0x8C.toByte(), 0x53, 0x00,
            // GCE Frame 1: 1cs (16ms = 60fps)
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x01, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            0x02, 0x02, 0x94.toByte(), 0x55, 0x00,
            0x3B
        )
        val scaledSeq = com.kidgamer0022.supernova.engine.GifFrameDecoder.decodeSequence(gif4x4Bytes, maxEdgePx = 2)
        assertNotNull(scaledSeq)
        assertEquals(2, scaledSeq!!.width)
        assertEquals(2, scaledSeq.height)
        assertEquals(16L, scaledSeq.minFrameDelayMs)
        assertTrue(scaledSeq.maxFps >= 59f)
        assertEquals(2, scaledSeq.frames.size)
        pipeline.release()
    }

    @Test
    fun testSmoothPlaybackPipelineTrackOrderGifPriorityAndLiveRenderer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.kidgamer0022.supernova.engine.GifFrameDecoder.clearCache()
        com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.clearAll()

        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()
        pipeline.markGlSurfaceState(true)

        // Even when TEXT_STICKER appears before MAIN_VIDEO in project.tracks, MAIN_VIDEO must stay bottom z-order for GL base pass
        val textTrack = com.kidgamer0022.supernova.model.Track(
            id = "t_text",
            name = "Overlay Text",
            type = com.kidgamer0022.supernova.model.TrackType.TEXT_STICKER,
            clips = listOf(
                com.kidgamer0022.supernova.model.ClipItem(
                    id = "c_text",
                    trackId = "t_text",
                    title = "Title",
                    type = com.kidgamer0022.supernova.model.ClipType.TEXT,
                    startTimeMs = 0L,
                    durationMs = 3000L
                )
            )
        )
        val mainTrack = com.kidgamer0022.supernova.model.Track(
            id = "t_main",
            name = "Main Video",
            type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
            clips = listOf(
                com.kidgamer0022.supernova.model.ClipItem(
                    id = "c_vid",
                    trackId = "t_main",
                    title = "Clip60fps.mp4",
                    type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
                    mediaUri = "file:///tmp/smooth_60.mp4",
                    startTimeMs = 0L,
                    durationMs = 3000L
                )
            )
        )
        val project = com.kidgamer0022.supernova.model.Project(
            id = "p_zorder",
            title = "ZOrder Test",
            tracks = listOf(textTrack, mainTrack)
        )

        val plan = pipeline.buildFramePlan(project, currentTimeMs = 500L)
        assertEquals(2, plan.layers.size)
        assertEquals("c_vid", plan.layers[0].clip.id)
        assertTrue(plan.layers[0].isRenderableByGlBasePass)
        assertEquals("c_text", plan.layers[1].clip.id)
        assertFalse(plan.layers[1].isRenderableByGlBasePass)

        // Verify live GpuTimelineRenderer submission with live time provider & GLTextureView idle guard
        var liveTime = 500L
        val renderer = com.kidgamer0022.supernova.engine.gpu.GpuTimelineRenderer(
            context = context,
            pipeline = pipeline,
            useProxiesProvider = { false },
            currentTimeMsProvider = { liveTime }
        )
        renderer.submitFramePlan(
            plan = plan,
            isPlaying = true,
            playbackSpeed = 1.0f,
            project = project,
            selectedClipId = "c_vid"
        )
        liveTime = 750L
        // Calling requestRenderIfIdle & onDrawFrame pre-surface must never throw
        val glView = com.kidgamer0022.supernova.engine.gpu.GLTextureView(context)
        glView.setContinuousRender(true)
        glView.requestRenderIfIdle()
        glView.setContinuousRender(false)
        renderer.onDrawFrame(null)
        renderer.releaseOnGlThread()

        // Verify GifFrameDecoder resident sequence takes priority over stale bucket cache
        val gif2Frames = byteArrayOf(
            0x47, 0x49, 0x46, 0x38, 0x39, 0x61,
            0x02, 0x00, 0x02, 0x00, 0x91.toByte(), 0x00, 0x00,
            0x00, 0x00, 0x00,
            0xFF.toByte(), 0x00, 0x00, // Index 1: RED
            0x00, 0x00, 0xFF.toByte(), // Index 2: BLUE
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            // Frame 0: 3cs (30ms), RED
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x03, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            0x02, 0x02, 0x8C.toByte(), 0x53, 0x00,
            // Frame 1: 3cs (30ms), BLUE
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x03, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            0x02, 0x02, 0x94.toByte(), 0x55, 0x00,
            0x3B
        )
        val seq = com.kidgamer0022.supernova.engine.GifFrameDecoder.getOrDecodeSequence("file:///tmp/priority.gif", gif2Frames, 540)
        assertNotNull(seq)
        // Even if caller passes coarse bucket=0L, sourceTimeMs=35L must resolve Frame 1 (BLUE), not stale frame 0!
        val frameAt35 = com.kidgamer0022.supernova.engine.gpu.GpuTexturePool.getBestCachedPreviewFrame(
            uriString = "file:///tmp/priority.gif",
            timeBucketMs = 0L,
            maxEdgePx = 540,
            sourceTimeMs = 35L
        )
        assertNotNull(frameAt35)
        assertEquals(android.graphics.Color.BLUE, frameAt35!!.second.getPixel(0, 0))
        pipeline.release()
    }

    @Test
    fun testTimelineAudioPlayerGlitchFreePlaybackAndLifecycle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audioPlayer = com.kidgamer0022.supernova.engine.TimelineAudioPlayer(context)
        val testProject = com.kidgamer0022.supernova.model.Project(
            id = "proj_audio_test",
            title = "Audio Sync Test",
            tracks = listOf(
                com.kidgamer0022.supernova.model.Track(
                    id = "track_audio_1",
                    name = "Voice Track",
                    type = com.kidgamer0022.supernova.model.TrackType.AUDIO,
                    isMuted = false,
                    clips = listOf(
                        com.kidgamer0022.supernova.model.ClipItem(
                            id = "clip_vo_normal",
                            title = "Normal Voice",
                            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
                            mediaUri = "file:///tmp/sample_vo.wav",
                            startTimeMs = 0L,
                            durationMs = 5000L,
                            volume = 0.85f,
                            speed = 1.0f,
                            isReversed = false
                        ),
                        com.kidgamer0022.supernova.model.ClipItem(
                            id = "clip_vo_reversed",
                            title = "Reversed Voice",
                            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
                            mediaUri = "file:///tmp/sample_reverse.wav",
                            startTimeMs = 0L,
                            durationMs = 5000L,
                            volume = 1.0f,
                            speed = 1.0f,
                            isReversed = true
                        )
                    )
                ),
                com.kidgamer0022.supernova.model.Track(
                    id = "track_muted_audio",
                    name = "Muted Track",
                    type = com.kidgamer0022.supernova.model.TrackType.AUDIO,
                    isMuted = true,
                    clips = listOf(
                        com.kidgamer0022.supernova.model.ClipItem(
                            id = "clip_muted",
                            title = "Muted Clip",
                            type = com.kidgamer0022.supernova.model.ClipType.AUDIO,
                            mediaUri = "file:///tmp/sample_muted.wav",
                            startTimeMs = 0L,
                            durationMs = 5000L
                        )
                    )
                )
            )
        )

        // 1. Initial play tick (initializes players safely without throwing)
        audioPlayer.sync(testProject, isPlaying = true, currentTimeMs = 0L)

        // 2. Continuous playback ticks (steady-state forward playback; zero seek thrashing)
        for (t in listOf(90L, 180L, 270L, 360L, 450L)) {
            audioPlayer.sync(testProject, isPlaying = true, currentTimeMs = t)
        }

        // 3. User scrub / jump (discontinuous jump > 1400ms handled with cooldown)
        audioPlayer.sync(testProject, isPlaying = true, currentTimeMs = 3500L)

        // 4. Project loop back (playhead wraps around to start < 250ms)
        audioPlayer.sync(testProject, isPlaying = true, currentTimeMs = 50L)

        // 5. Paused playhead scrubbing (syncs position without starting playback)
        audioPlayer.sync(testProject, isPlaying = false, currentTimeMs = 800L)
        audioPlayer.sync(testProject, isPlaying = false, currentTimeMs = 1200L)

        // 6. Asynchronous batch sync and clean shutdown
        audioPlayer.syncAsync(testProject, isPlaying = true, currentTimeMs = 1500L)
        audioPlayer.releaseAll()
        audioPlayer.shutdown()
    }

    @Test
    fun testMoveLayersUpZOrderTrackReorderAndSerialization() {
        val repo = ProjectRepository()
        val mainTrack = com.kidgamer0022.supernova.model.Track(
            id = "track_main",
            name = "Main Video",
            type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
            clips = listOf(
                com.kidgamer0022.supernova.model.ClipItem(
                    id = "clip_bg",
                    trackId = "track_main",
                    title = "Background Video",
                    type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
                    startTimeMs = 0L,
                    durationMs = 5000L
                )
            )
        )
        val overlayTrack = com.kidgamer0022.supernova.model.Track(
            id = "track_overlay",
            name = "Overlay",
            type = com.kidgamer0022.supernova.model.TrackType.OVERLAY,
            clips = listOf(
                com.kidgamer0022.supernova.model.ClipItem(
                    id = "clip_overlay",
                    trackId = "track_overlay",
                    title = "Overlay Card",
                    type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
                    startTimeMs = 0L,
                    durationMs = 5000L
                )
            )
        )
        val textTrack = com.kidgamer0022.supernova.model.Track(
            id = "track_text",
            name = "Text & Stickers",
            type = com.kidgamer0022.supernova.model.TrackType.TEXT_STICKER,
            clips = listOf(
                com.kidgamer0022.supernova.model.ClipItem(
                    id = "clip_text_a",
                    trackId = "track_text",
                    title = "Title A",
                    type = com.kidgamer0022.supernova.model.ClipType.TEXT,
                    startTimeMs = 0L,
                    durationMs = 5000L
                ),
                com.kidgamer0022.supernova.model.ClipItem(
                    id = "clip_text_b",
                    trackId = "track_text",
                    title = "Sticker B",
                    type = com.kidgamer0022.supernova.model.ClipType.STICKER,
                    startTimeMs = 0L,
                    durationMs = 5000L
                )
            )
        )

        val initialProject = com.kidgamer0022.supernova.model.Project(
            id = "proj_layers_test",
            title = "Layer Reorder Project",
            tracks = listOf(mainTrack, overlayTrack, textTrack)
        )
        repo.createNewProject(initialProject)

        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()

        // Default render order: clip_bg -> clip_overlay -> clip_text_a -> clip_text_b
        val initialPlan = pipeline.buildFramePlan(repo.currentProject.value, 500L)
        assertEquals(
            listOf("clip_bg", "clip_overlay", "clip_text_a", "clip_text_b"),
            initialPlan.layers.map { it.clip.id }
        )

        // Move clip_overlay up over clip_text_a
        vm.selectClip("clip_overlay")
        vm.moveSelectedClipLayerUp()
        val afterFirstUp = pipeline.buildFramePlan(repo.currentProject.value, 500L)
        assertEquals(
            listOf("clip_bg", "clip_text_a", "clip_overlay", "clip_text_b"),
            afterFirstUp.layers.map { it.clip.id }
        )

        // Move clip_text_a (same-track overlap with clip_text_b) up all the way to the top
        assertTrue(repo.moveClipLayerUp("clip_text_a"))
        assertTrue(repo.moveClipLayerUp("clip_text_a"))
        val afterTextUp = pipeline.buildFramePlan(repo.currentProject.value, 500L)
        assertEquals(
            listOf("clip_bg", "clip_overlay", "clip_text_b", "clip_text_a"),
            afterTextUp.layers.map { it.clip.id }
        )

        // Already at top returns false and posts feedback
        vm.moveClipLayerUp("clip_text_a")
        assertFalse(repo.moveClipLayerUp("clip_text_a"))

        // Adding a new non-main clip places it above existing custom zOrder layers
        val extraText = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_text_c",
            trackId = "track_text",
            title = "Top Caption C",
            type = com.kidgamer0022.supernova.model.ClipType.TEXT,
            startTimeMs = 0L,
            durationMs = 5000L
        )
        repo.addClipToTrack("track_text", extraText)
        val afterAddPlan = pipeline.buildFramePlan(repo.currentProject.value, 500L)
        assertEquals("clip_text_c", afterAddPlan.layers.last().clip.id)

        // Move clip_text_c down one layer
        assertTrue(repo.moveClipLayerDown("clip_text_c"))
        val afterDownPlan = pipeline.buildFramePlan(repo.currentProject.value, 500L)
        assertEquals("clip_text_a", afterDownPlan.layers.last().clip.id)

        // JSON codec round-trip preserves zOrder
        val encodedJson = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(repo.currentProject.value)
        val decodedProject = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encodedJson)
        assertNotNull(decodedProject)
        val decodedC = decodedProject!!.findClip("clip_text_c")!!
        val currentC = repo.currentProject.value.findClip("clip_text_c")!!
        assertEquals(currentC.zOrder, decodedC.zOrder)

        // Timeline track reordering: move track_text up -> swaps with track_overlay
        assertTrue(repo.moveTrackUp("track_text"))
        assertEquals(
            listOf("track_main", "track_text", "track_overlay"),
            repo.currentProject.value.tracks.map { it.id }
        )
        assertTrue(repo.moveTrackDown("track_text"))
        assertEquals(
            listOf("track_main", "track_overlay", "track_text"),
            repo.currentProject.value.tracks.map { it.id }
        )

        // Undo track move restores order
        assertTrue(repo.undo() != null)
        assertEquals(
            listOf("track_main", "track_text", "track_overlay"),
            repo.currentProject.value.tracks.map { it.id }
        )
        assertTrue(repo.redo() != null)
        assertEquals(
            listOf("track_main", "track_overlay", "track_text"),
            repo.currentProject.value.tracks.map { it.id }
        )

        pipeline.release()
    }

    @Test
    fun testMoveTransformValuesSkewPerspectiveZAndSerialization() {
        val repo = ProjectRepository()
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "transform_pad_clip",
            trackId = "",
            title = "SubjectCutout.png",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 4000L
        )
        repo.createNewProject(
            com.kidgamer0022.supernova.model.Project(
                id = "proj_transform",
                title = "Transform Test",
                tracks = listOf(
                    com.kidgamer0022.supernova.model.Track(
                        id = "track_main",
                        name = "Main Track",
                        type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
                        clips = listOf(clip.copy(trackId = "track_main"))
                    )
                )
            )
        )

        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        vm.selectClip("transform_pad_clip")
        vm.setToolTab(com.kidgamer0022.supernova.ui.EditorToolTab.TRANSFORM)
        assertEquals(com.kidgamer0022.supernova.ui.EditorToolTab.TRANSFORM, vm.activeToolTab.value)

        // Move (X, Y, Z) + perspective scale helper
        vm.seek(0L)
        vm.setMovePosition(125f, -64f, 180f)
        val afterMove = repo.currentProject.value.findClip("transform_pad_clip")!!
        assertEquals(125f, afterMove.baseTransform.positionX, 0.01f)
        assertEquals(-64f, afterMove.baseTransform.positionY, 0.01f)
        assertEquals(180f, afterMove.baseTransform.positionZ, 0.01f)
        assertTrue(KeyframeEvaluator.perspectiveScaleForZ(180f) > 1.15f)
        assertTrue(KeyframeEvaluator.perspectiveScaleForZ(-180f) < 0.9f)

        // Rotation + non-uniform Scale X/Y + Skew X/Y
        vm.setRotationValue(-32.5f)
        vm.setScaleValues(1.75f, 0.85f)
        vm.setSkewValues(22f, -14f)

        val eval = KeyframeEvaluator.evaluateClipTransform(
            repo.currentProject.value.findClip("transform_pad_clip")!!,
            0L
        )
        assertEquals(-32.5f, eval.rotation, 0.01f)
        assertEquals(1.75f, eval.scaleX, 0.01f)
        assertEquals(0.85f, eval.scaleY, 0.01f)
        assertEquals(22f, eval.skewX, 0.01f)
        assertEquals(-14f, eval.skewY, 0.01f)

        // Toggle keyframes for all 4 TransformPadModes at t = 0 and interpolate at t = 2000ms
        vm.toggleTransformPadKeyframe(com.kidgamer0022.supernova.ui.components.TransformPadMode.MOVE)
        vm.toggleTransformPadKeyframe(com.kidgamer0022.supernova.ui.components.TransformPadMode.ROTATE)
        vm.toggleTransformPadKeyframe(com.kidgamer0022.supernova.ui.components.TransformPadMode.SCALE)
        vm.toggleTransformPadKeyframe(com.kidgamer0022.supernova.ui.components.TransformPadMode.SKEW)

        vm.seek(2000L)
        vm.setMovePosition(25f, 36f, 0f)
        vm.setRotationValue(32.5f)
        vm.setScaleValues(1.25f, 1.35f)
        vm.setSkewValues(-10f, 6f)

        val midEval = KeyframeEvaluator.evaluateClipTransform(
            repo.currentProject.value.findClip("transform_pad_clip")!!,
            1000L
        )
        assertEquals(75f, midEval.positionX, 2f)
        assertEquals(-14f, midEval.positionY, 2f)
        assertEquals(90f, midEval.positionZ, 2f)
        assertEquals(0f, midEval.rotation, 2f)
        assertEquals(1.50f, midEval.scaleX, 0.05f)
        assertEquals(1.10f, midEval.scaleY, 0.05f)
        assertEquals(6f, midEval.skewX, 1.5f)
        assertEquals(-4f, midEval.skewY, 1.5f)

        // JSON codec round-trip preserves positionZ, scaleX, scaleY, skewX, skewY
        val json = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(repo.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(json)!!
        val decodedClip = decoded.findClip("transform_pad_clip")!!
        val decodedMid = KeyframeEvaluator.evaluateClipTransform(decodedClip, 1000L)
        assertEquals(midEval.positionZ, decodedMid.positionZ, 0.01f)
        assertEquals(midEval.scaleX, decodedMid.scaleX, 0.01f)
        assertEquals(midEval.scaleY, decodedMid.scaleY, 0.01f)
        assertEquals(midEval.skewX, decodedMid.skewX, 0.01f)
        assertEquals(midEval.skewY, decodedMid.skewY, 0.01f)

        // Reset modes at t = 2000ms
        vm.resetTransformPadMode(com.kidgamer0022.supernova.ui.components.TransformPadMode.SKEW)
        vm.resetTransformPadMode(com.kidgamer0022.supernova.ui.components.TransformPadMode.SCALE)
        val afterReset = KeyframeEvaluator.evaluateClipTransform(
            repo.currentProject.value.findClip("transform_pad_clip")!!,
            2000L
        )
        assertEquals(0f, afterReset.skewX, 0.01f)
        assertEquals(0f, afterReset.skewY, 0.01f)
        assertEquals(1.0f, afterReset.scaleX, 0.01f)
        assertEquals(1.0f, afterReset.scaleY, 0.01f)
    }

    @Test
    fun testRapidLayerDragAtomicDeltasLiveGlSyncAndPanMapping() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ProjectRepository()
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "drag_clip",
            trackId = "t_main",
            title = "Layer",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 4000L
        )
        val nullRig = com.kidgamer0022.supernova.model.ClipItem(
            id = "parent_null",
            trackId = "t_null",
            title = "Parent Null",
            type = com.kidgamer0022.supernova.model.ClipType.NULL_OBJECT,
            startTimeMs = 0L,
            durationMs = 4000L,
            baseTransform = com.kidgamer0022.supernova.model.TransformState(rotation = 90f, scaleX = 2.0f, scaleY = 1.0f),
            nullConfig = com.kidgamer0022.supernova.model.NullConfig()
        )
        val cameraClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "cam_rig",
            trackId = "t_null",
            title = "Camera",
            type = com.kidgamer0022.supernova.model.ClipType.CAMERA,
            startTimeMs = 0L,
            durationMs = 4000L,
            cameraConfig = com.kidgamer0022.supernova.model.CameraConfig(zoom = 2.0f, rollDegrees = 90f, isActive = true)
        )
        val childClip = clip.copy(id = "child_clip", parentClipId = "parent_null")
        repo.createNewProject(
            com.kidgamer0022.supernova.model.Project(
                id = "drag_proj",
                title = "Drag Sync",
                tracks = listOf(
                    com.kidgamer0022.supernova.model.Track(
                        id = "t_main",
                        name = "Main Track",
                        type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
                        clips = listOf(clip, childClip)
                    ),
                    com.kidgamer0022.supernova.model.Track(
                        id = "t_null",
                        name = "Rig Track",
                        type = com.kidgamer0022.supernova.model.TrackType.OVERLAY,
                        clips = listOf(nullRig, cameraClip)
                    )
                )
            )
        )

        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        vm.selectClip("drag_clip")
        vm.seek(0L)

        // 1. Rapid sequential atomic deltas (simulating multiple pointer events within one frame)
        repeat(25) {
            vm.adjustMoveDelta(4.5f, -3.0f, 2.0f)
            vm.adjustRotationDelta(3.0f)
            vm.adjustScaleFactor(1.02f, 1.01f, linked = false)
            vm.adjustSkewDelta(0.8f, -0.4f)
        }
        val evalAfterBase = KeyframeEvaluator.evaluateClipTransform(
            repo.currentProject.value.findClip("drag_clip")!!,
            0L
        )
        assertEquals(112.5f, evalAfterBase.positionX, 0.05f)
        assertEquals(-75.0f, evalAfterBase.positionY, 0.05f)
        assertEquals(50.0f, evalAfterBase.positionZ, 0.05f)
        assertEquals(75.0f, evalAfterBase.rotation, 0.05f)
        assertEquals(Math.pow(1.02, 25.0).toFloat(), evalAfterBase.scaleX, 0.01f)
        assertEquals(Math.pow(1.01, 25.0).toFloat(), evalAfterBase.scaleY, 0.01f)
        assertEquals(20.0f, evalAfterBase.skewX, 0.05f)
        assertEquals(-10.0f, evalAfterBase.skewY, 0.05f)

        // Also verify atomic deltas when keyframes are active at the playhead
        vm.toggleTransformPadKeyframe(com.kidgamer0022.supernova.ui.components.TransformPadMode.MOVE)
        vm.toggleTransformPadKeyframe(com.kidgamer0022.supernova.ui.components.TransformPadMode.ROTATE)
        vm.seek(1000L)
        repeat(10) {
            vm.adjustMoveDelta(-2.0f, 5.0f, null)
            vm.adjustRotationDelta(-1.5f)
        }
        val evalAt1s = KeyframeEvaluator.evaluateClipTransform(
            repo.currentProject.value.findClip("drag_clip")!!,
            1000L
        )
        assertEquals(92.5f, evalAt1s.positionX, 0.1f)
        assertEquals(-25.0f, evalAt1s.positionY, 0.1f)
        assertEquals(60.0f, evalAt1s.rotation, 0.1f)

        // 2. Verify paused GpuTimelineRenderer live scene submission & base-pass gating
        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()
        val renderer = com.kidgamer0022.supernova.engine.gpu.GpuTimelineRenderer(
            context = context,
            pipeline = pipeline,
            useProxiesProvider = { false },
            currentTimeMsProvider = { 1000L }
        )
        renderer.submitLiveScene(
            project = repo.currentProject.value,
            selectedClipId = "drag_clip",
            isPlaying = false,
            renderGlBasePass = false
        )
        renderer.onDrawFrame(null)
        renderer.submitLiveScene(
            project = repo.currentProject.value,
            selectedClipId = "drag_clip",
            isPlaying = false,
            renderGlBasePass = true
        )
        renderer.onDrawFrame(null)
        renderer.releaseOnGlThread()

        // 3. Verify inverse screen-to-local pan mapping compensates for camera zoom/roll + parent Null rig
        // Camera zoom = 2, roll = +90deg: viewport (40, 0) -> after invZoom (20, 0) -> after rot(+90deg): (0, 20).
        // Parent Null rot = +90deg, scaleX = 2, scaleY = 1: unrotate(-90deg) -> (20, 0) -> div scale (2, 1) -> (10, 0).
        val (localDx, localDy) = com.kidgamer0022.supernova.ui.components.mapViewportPanToClipLocalDelta(
            project = repo.currentProject.value,
            clipId = "child_clip",
            currentTimeMs = 0L,
            panX = 40f,
            panY = 0f
        )
        assertEquals(10.0f, localDx, 0.05f)
        assertEquals(0.0f, localDy, 0.05f)
    }

    @Test
    fun testVideoLibraryAdminKeyAndModels() {
        val validKey = "84yo9&j@e+n(s0d7u6mfrQ2lzh)ai3bct-gwkx5pb$#_1"
        assertTrue(com.kidgamer0022.supernova.data.VideoLibraryAdminManager.verifyAdminKey(validKey))
        assertFalse(com.kidgamer0022.supernova.data.VideoLibraryAdminManager.verifyAdminKey(""))
        assertFalse(com.kidgamer0022.supernova.data.VideoLibraryAdminManager.verifyAdminKey("wrong_admin_key"))

        val clip = com.kidgamer0022.supernova.model.VideoLibraryClip(
            id = "clip_123",
            title = "Cyberpunk VFX Overlay",
            description = "Neon light leak overlay for transitions",
            category = com.kidgamer0022.supernova.model.VideoLibraryCategory.VFX.label,
            videoUrl = "https://example.com/assets/neon.mp4",
            sourceKind = com.kidgamer0022.supernova.model.VideoLibraryClip.SOURCE_KIND_URL,
            fileSizeBytes = 5000000L,
            durationMs = 6000L,
            mimeType = "video/mp4"
        )
        val createMap = clip.toCreateMap("admin_uid_1")
        assertEquals("Cyberpunk VFX Overlay", createMap["title"])
        assertEquals("VFX & Overlays", createMap["category"])
        assertEquals("public", createMap["visibility"])
        assertEquals("admin_uid_1", createMap["uploadedByUid"])

        val editMap = com.kidgamer0022.supernova.model.VideoLibraryClip.toEditMetadataMap(
            title = "Updated Title",
            description = "New description",
            category = "Cinematic"
        )
        assertEquals("Updated Title", editMap["title"])
        assertEquals("New description", editMap["description"])
        assertEquals("Cinematic", editMap["category"])
        assertNotNull(editMap["updatedAt"])

        val safeId = com.kidgamer0022.supernova.data.VideoLibraryDownloadStore.sanitizeClipId("clip/bad#name!123")
        assertTrue(safeId.matches(Regex("^[a-zA-Z0-9_\\-]+$")))
    }

    @Test
    fun testPower200EffectsAnd25000PresetsAnd3DStore() {
        val all = com.kidgamer0022.supernova.data.EffectCatalog.allPresets
        val powerFx = all.filter { it.id.startsWith("power_fx_") }
        val presets25k = all.filter { it.id.startsWith("csv_preset_") }

        assertEquals("Expected all 200 power effects loaded", 200, powerFx.size)
        assertEquals("Expected all 25,000 presets loaded", 25000, presets25k.size)
        assertTrue("Expected total presets >= 27668, got ${all.size}", all.size >= 27668)
        assertEquals("All preset IDs must remain unique", all.size, all.map { it.id }.distinct().size)
        assertEquals("All preset names must remain unique", all.size, all.map { it.name }.distinct().size)

        val textBehind = com.kidgamer0022.supernova.data.EffectCatalog.findById("power_fx_27401")!!
        assertEquals("AI Subject", textBehind.category)
        assertEquals("Text Behind Subject", textBehind.name)
        assertEquals("Text", textBehind.paramALabel)

        val preset2401 = com.kidgamer0022.supernova.data.EffectCatalog.findById("csv_preset_2401")!!
        assertEquals("Color & Grading", preset2401.category)
        assertEquals(0xFFFFB000L, preset2401.defaultColorHex)

        val aiSubjectFiltered = com.kidgamer0022.supernova.data.EffectCatalog.filterPresets(
            category = "AI Subject",
            query = "Subject"
        )
        assertTrue(aiSubjectFiltered.isNotEmpty())
        assertTrue(aiSubjectFiltered.all { it.category == "AI Subject" })

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        com.kidgamer0022.supernova.data.Studio3DObjectStore.clearAll(app)
        val cfg = com.kidgamer0022.supernova.model.Model3DConfig(
            source = com.kidgamer0022.supernova.model.Model3DSource.EXTRUDED_TEXT,
            extrudedText = "STUDIO 3D",
            materialColorHex = 0xFFD580FFL,
            metallic = 0.72f,
            renderMode = com.kidgamer0022.supernova.model.RenderMode3D.WIREFRAME
        )
        val saved = com.kidgamer0022.supernova.data.Studio3DObjectStore.saveCreation(app, "Neon Logo", cfg)
        com.kidgamer0022.supernova.data.Studio3DObjectStore.initialize(app, forceReload = true)
        val reloaded = com.kidgamer0022.supernova.data.Studio3DObjectStore.creations.value
        assertEquals(1, reloaded.size)
        assertEquals(saved.id, reloaded.first().id)
        assertEquals("Neon Logo", reloaded.first().name)
        assertEquals("STUDIO 3D", reloaded.first().config.extrudedText)
        assertEquals(0xFFD580FFL, reloaded.first().config.materialColorHex)
        assertEquals(com.kidgamer0022.supernova.model.RenderMode3D.WIREFRAME, reloaded.first().config.renderMode)

        com.kidgamer0022.supernova.data.Studio3DObjectStore.deleteCreation(app, saved.id)
        assertTrue(com.kidgamer0022.supernova.data.Studio3DObjectStore.creations.value.isEmpty())
    }

    @Test
    fun testOpticalFiltersOptionsOnlyEffectsMoveAndLayerRenameDelete() {
        val fx1 = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_1",
            type = com.kidgamer0022.supernova.model.EffectType.CHROMATIC_ABERRATION,
            presetId = "fx_neon",
            customName = "Neon Edge",
            startOffsetMs = 0L,
            durationMs = 2000L
        )
        val fx2 = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_2",
            type = com.kidgamer0022.supernova.model.EffectType.MOTION_BLUR,
            presetId = "fx_blur",
            customName = "Directional Blur",
            startOffsetMs = 500L,
            durationMs = 1500L
        )
        val clip1 = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_fx_test",
            trackId = "track_1",
            title = "Clip A",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 6000L,
            effects = listOf(fx1, fx2)
        )
        val clip2 = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_layer_2",
            trackId = "track_2",
            title = "Overlay B",
            type = com.kidgamer0022.supernova.model.ClipType.TEXT,
            startTimeMs = 1000L,
            durationMs = 3000L
        )
        val repo = ProjectRepository()
        repo.createNewProject(
            com.kidgamer0022.supernova.model.Project(
                id = "proj_fx_layers",
                title = "Effects & Layers",
                tracks = listOf(
                    com.kidgamer0022.supernova.model.Track(
                        id = "track_1",
                        name = "Main Layer",
                        type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
                        clips = listOf(clip1)
                    ),
                    com.kidgamer0022.supernova.model.Track(
                        id = "track_2",
                        name = "Overlay Layer",
                        type = com.kidgamer0022.supernova.model.TrackType.OVERLAY,
                        clips = listOf(clip2)
                    )
                )
            )
        )
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        // Optical filter scaling & master/clip application
        val tealOrange = com.kidgamer0022.supernova.ui.components.OpticalFilterCatalog.presets.first { it.id == "teal_orange" }
        val halfScaled = com.kidgamer0022.supernova.ui.components.OpticalFilterCatalog.scaleSettings(tealOrange, 0.5f)
        assertEquals(0.5f, halfScaled.lutIntensity, 0.01f)
        assertEquals(7.0f, halfScaled.temperature, 0.05f)

        vm.selectClip("clip_fx_test")
        vm.applyOpticalFilterPreset(halfScaled, tealOrange.name)
        val gradedClip = repo.currentProject.value.findClip("clip_fx_test")!!
        assertEquals(com.kidgamer0022.supernova.model.LutPreset.TEAL_AND_ORANGE, gradedClip.colorGrading.lutPreset)
        assertEquals(0.5f, gradedClip.colorGrading.lutIntensity, 0.01f)

        // Move effect window & reorder via Options methods
        vm.moveEffectWindow(effectId = "fx_1", startOffsetMs = 1200L, durationMs = 2500L)
        vm.reorderEffect(effectId = "fx_2", moveUp = true)
        val updatedFxList = repo.currentProject.value.findClip("clip_fx_test")!!.effects
        assertEquals("fx_2", updatedFxList[0].id)
        assertEquals("fx_1", updatedFxList[1].id)
        assertEquals(1200L, updatedFxList[1].startOffsetMs)
        assertEquals(2500L, updatedFxList[1].durationMs)

        // Move clip timing via Options & rename/delete tracks
        vm.moveClipTimingFromOptions("clip_layer_2", startTimeMs = 2200L, durationMs = 2800L)
        val movedClip2 = repo.currentProject.value.findClip("clip_layer_2")!!
        assertEquals(2200L, movedClip2.startTimeMs)
        assertEquals(2800L, movedClip2.durationMs)

        vm.renameTrack("track_2", "Foreground Titles")
        assertEquals("Foreground Titles", repo.currentProject.value.tracks.first { it.id == "track_2" }.name)

        vm.deleteTrack("track_2")
        assertEquals(1, repo.currentProject.value.tracks.size)
        assertNull(repo.currentProject.value.tracks.find { it.id == "track_2" })
        // Last remaining track cannot be deleted
        vm.deleteTrack("track_1")
        assertEquals(1, repo.currentProject.value.tracks.size)
    }

    @Test
    fun testBlender3DAnimatorKeyframesPersistenceAndBaking() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        com.kidgamer0022.supernova.data.Studio3DObjectStore.clearAll(app)

        val cfg = com.kidgamer0022.supernova.model.Model3DConfig(
            source = com.kidgamer0022.supernova.model.Model3DSource.PRIMITIVE,
            primitiveShape = com.kidgamer0022.supernova.model.Primitive3DShape.TORUS,
            materialColorHex = 0xFFFF6D00L
        )
        val keyframes = listOf(
            com.kidgamer0022.supernova.model.Keyframe3DEntry(
                timeMs = 0L,
                posX = -0.4f,
                posY = 0.2f,
                depthZ = -40f,
                rotationX = 10f,
                rotationY = -20f,
                rotationZ = 0f,
                modelScale = 0.8f,
                easingLabel = "Linear"
            ),
            com.kidgamer0022.supernova.model.Keyframe3DEntry(
                timeMs = 4000L,
                posX = 0.4f,
                posY = -0.2f,
                depthZ = 60f,
                rotationX = 90f,
                rotationY = 140f,
                rotationZ = 180f,
                modelScale = 1.6f,
                easingLabel = "Bounce"
            )
        )
        val saved = com.kidgamer0022.supernova.data.Studio3DObjectStore.saveCreation(
            context = app,
            name = "Spinning Torus",
            config = cfg,
            durationMs = 4000L,
            keyframes = keyframes
        )
        com.kidgamer0022.supernova.data.Studio3DObjectStore.initialize(app, forceReload = true)
        val reloaded = com.kidgamer0022.supernova.data.Studio3DObjectStore.creations.value.first { it.id == saved.id }
        assertEquals(4000L, reloaded.durationMs)
        assertEquals(2, reloaded.keyframes.size)
        assertEquals("Bounce", reloaded.keyframes[1].easingLabel)
        assertEquals(180f, reloaded.keyframes[1].rotationZ, 0.01f)

        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = ProjectRepository())
        val bakedClip = vm.buildAnimated3DClip(
            title = "Spinning Torus",
            config = cfg,
            durationMs = 4000L,
            keyframes = keyframes,
            startTimeMs = 500L
        )
        assertEquals(com.kidgamer0022.supernova.model.ClipType.MODEL_3D, bakedClip.type)
        assertEquals(500L, bakedClip.startTimeMs)
        assertEquals(4000L, bakedClip.durationMs)
        assertTrue(bakedClip.keyframeTracks.containsKey(com.kidgamer0022.supernova.model.AnimatableProperty.ROTATION_X_3D))
        assertTrue(bakedClip.keyframeTracks.containsKey(com.kidgamer0022.supernova.model.AnimatableProperty.ROTATION_Y_3D))
        assertTrue(bakedClip.keyframeTracks.containsKey(com.kidgamer0022.supernova.model.AnimatableProperty.ROTATION_Z_3D))
        assertTrue(bakedClip.keyframeTracks.containsKey(com.kidgamer0022.supernova.model.AnimatableProperty.DEPTH_Z_3D))
        assertEquals(2, bakedClip.keyframeTracks[com.kidgamer0022.supernova.model.AnimatableProperty.ROTATION_Z_3D]?.keyframes?.size)

        com.kidgamer0022.supernova.data.Studio3DObjectStore.deleteCreation(app, saved.id)
    }

    @Test
    fun test10Languages10UiStylesCustomThemeControlsAndWallpaperPersistence() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()

        // 10 languages with distinct localized navigation strings
        assertEquals(10, com.kidgamer0022.supernova.ui.theme.AppLanguage.entries.size)
        val settingsTitles = com.kidgamer0022.supernova.ui.theme.AppLanguage.entries.map {
            com.kidgamer0022.supernova.ui.theme.appStringsFor(it).settingsTitle
        }
        assertTrue(settingsTitles.all { it.isNotBlank() })
        assertTrue(settingsTitles.distinct().size >= 9)

        // 10 UI styles and ThemeManager custom UI controls + wallpaper persistence
        assertEquals(10, com.kidgamer0022.supernova.ui.theme.StudioUiStyle.entries.size)
        com.kidgamer0022.supernova.ui.theme.ThemeManager.resetUiConfig(app)
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setUiStyle(
            style = com.kidgamer0022.supernova.ui.theme.StudioUiStyle.NEON_GLASS,
            applyStyleDefaults = true,
            context = app
        )
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setCornerRadiusDp(24f, app)
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setButtonScale(1.22f, app)
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setBackgroundImageUri(android.net.Uri.parse("https://example.com/bg.jpg"), app)
        com.kidgamer0022.supernova.ui.theme.ThemeManager.setBackgroundScrimAlpha(0.55f, app)

        com.kidgamer0022.supernova.ui.theme.ThemeManager.initialize(app, forceReload = true)
        val cfg = com.kidgamer0022.supernova.ui.theme.ThemeManager.uiConfig.value
        assertEquals(com.kidgamer0022.supernova.ui.theme.StudioUiStyle.NEON_GLASS, cfg.uiStyle)
        assertEquals(24f, cfg.cornerRadiusDp, 0.01f)
        assertEquals(1.22f, cfg.buttonScale, 0.01f)
        assertEquals("https://example.com/bg.jpg", cfg.backgroundImageUri)
        assertEquals(0.55f, cfg.backgroundScrimAlpha, 0.01f)

        com.kidgamer0022.supernova.ui.theme.ThemeManager.resetUiConfig(app)
        assertNull(com.kidgamer0022.supernova.ui.theme.ThemeManager.uiConfig.value.backgroundImageUri)
    }

    @Test
    fun testNewgroundsParser50MbLibraryModelsAndAutoSaveImports() {
        val sampleHtml = """
            <div class="item-audiosubmission" data-author="Waterflame">
                <a href="/audio/listen/987654"><span>Glorious Morning Remix</span></a>
                <span class="genre">Electronic</span>
                <span class="duration">03:45</span>
            </div>
        """.trimIndent()
        val parsed = com.kidgamer0022.supernova.data.remote.NewgroundsAudioClient.parseTracksFromHtml(sampleHtml)
        assertEquals(1, parsed.size)
        assertEquals("987654", parsed[0].id)
        assertEquals("Glorious Morning Remix", parsed[0].title)
        assertEquals("Waterflame", parsed[0].artist)
        assertEquals(225, parsed[0].durationSec)
        assertEquals("https://www.newgrounds.com/audio/listen/987654", parsed[0].listenUrl)

        val listenPageHtml = """
            <script>embedController([{"url":"https:\/\/audio.ngfiles.com\/987000\/987654_Glorious.mp3?f12345"}]);</script>
        """.trimIndent()
        val extractedUrl = com.kidgamer0022.supernova.data.remote.NewgroundsAudioClient.extractAudioUrlFromListenHtml(listenPageHtml)
        assertEquals("https://audio.ngfiles.com/987000/987654_Glorious.mp3?f12345", extractedUrl)

        // 50 MB direct upload limit & mediaKind detection
        assertEquals(52_428_800L, com.kidgamer0022.supernova.data.remote.FirestoreVideoLibraryRepository.MAX_UPLOAD_VIDEO_BYTES)
        val photoClip = com.kidgamer0022.supernova.model.VideoLibraryClip(id = "p1", title = "Sky", mimeType = "image/png")
        val audioClip = com.kidgamer0022.supernova.model.VideoLibraryClip(id = "a1", title = "Beat", mimeType = "audio/mpeg")
        val videoClip = com.kidgamer0022.supernova.model.VideoLibraryClip(id = "v1", title = "Clip", mimeType = "video/mp4")
        assertEquals(com.kidgamer0022.supernova.model.LibraryMediaKind.PHOTO, photoClip.mediaKind)
        assertEquals(com.kidgamer0022.supernova.model.LibraryMediaKind.AUDIO, audioClip.mediaKind)
        assertEquals(com.kidgamer0022.supernova.model.LibraryMediaKind.VIDEO, videoClip.mediaKind)

        // External/imported registration saves image/gif/video to Media and audio to Audio
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val tmpDir = java.io.File(app.cacheDir, "import_unit_test").apply { mkdirs() }
        val gifFile = java.io.File(tmpDir, "anim.gif").apply { writeBytes(byteArrayOf('G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte())) }
        val audioFile = java.io.File(tmpDir, "track.mp3").apply { writeBytes(byteArrayOf(0x49, 0x44, 0x33, 0x03)) }
        val gifUri = com.kidgamer0022.supernova.data.DeviceMediaScanner.registerExternalFileInStudioLibrary(app, gifFile, "image/gif", "Anim GIF")
        val audioUri = com.kidgamer0022.supernova.data.DeviceMediaScanner.registerExternalFileInStudioLibrary(app, audioFile, "audio/mpeg", "NG Beat")
        assertTrue(gifUri.toString().contains("anim.gif"))
        assertTrue(audioUri.toString().contains("track.mp3"))
    }

    @Test
    fun testProfessionalUiModePersistenceAndQuickCreateHelpers() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        com.kidgamer0022.supernova.data.StudioSettingsManager.resetToDefaults(app)
        assertEquals(
            com.kidgamer0022.supernova.data.EditorUiMode.STANDARD,
            com.kidgamer0022.supernova.data.StudioSettingsManager.settings.value.editorUiMode
        )

        com.kidgamer0022.supernova.data.StudioSettingsManager.setEditorUiMode(
            com.kidgamer0022.supernova.data.EditorUiMode.SIMPLE,
            app
        )
        com.kidgamer0022.supernova.data.StudioSettingsManager.initialize(app, forceReload = true)
        assertEquals(
            com.kidgamer0022.supernova.data.EditorUiMode.SIMPLE,
            com.kidgamer0022.supernova.data.StudioSettingsManager.settings.value.editorUiMode
        )

        com.kidgamer0022.supernova.data.StudioSettingsManager.setEditorUiMode(
            com.kidgamer0022.supernova.data.EditorUiMode.PROFESSIONAL,
            app
        )
        com.kidgamer0022.supernova.data.StudioSettingsManager.initialize(app, forceReload = true)
        assertEquals(
            com.kidgamer0022.supernova.data.EditorUiMode.PROFESSIONAL,
            com.kidgamer0022.supernova.data.StudioSettingsManager.settings.value.editorUiMode
        )

        com.kidgamer0022.supernova.data.StudioSettingsManager.resetToDefaults(app)
        assertEquals(
            com.kidgamer0022.supernova.data.EditorUiMode.STANDARD,
            com.kidgamer0022.supernova.data.StudioSettingsManager.settings.value.editorUiMode
        )

        com.kidgamer0022.supernova.ui.theme.AppLanguage.entries.forEach { lang ->
            val s = com.kidgamer0022.supernova.ui.theme.appStringsFor(lang)
            assertTrue(s.workspaceUiMode.isNotBlank())
            assertTrue(s.uiModeSimple.isNotBlank())
            assertTrue(s.uiModeStandard.isNotBlank())
            assertTrue(s.uiModeProfessional.isNotBlank())
        }

        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        vm.createQuickNullClip()
        vm.createQuickLightClip()
        vm.createQuickCameraClip()
        val allTypes = repo.currentProject.value.tracks.flatMap { it.clips }.map { it.type }
        assertTrue(allTypes.contains(com.kidgamer0022.supernova.model.ClipType.NULL_OBJECT))
        assertTrue(allTypes.contains(com.kidgamer0022.supernova.model.ClipType.LIGHT))
        assertTrue(allTypes.contains(com.kidgamer0022.supernova.model.ClipType.CAMERA))
    }

    @Test
    fun testProWorkstationTransformFlipResolutionFpsAndTrackVisibility() {
        val repo = ProjectRepository(seedSampleProjects = true)
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        vm.setProjectResolution(com.kidgamer0022.supernova.model.ExportResolution.UHD_4K)
        vm.setProjectFrameRate(com.kidgamer0022.supernova.model.FrameRate.FPS_24)
        assertEquals(com.kidgamer0022.supernova.model.ExportResolution.UHD_4K, repo.currentProject.value.resolution)
        assertEquals(com.kidgamer0022.supernova.model.FrameRate.FPS_24, repo.currentProject.value.frameRate)

        val mainTrack = repo.currentProject.value.tracks.first()
        val firstClip = mainTrack.clips.first()
        vm.selectClip(firstClip.id)

        vm.toggleClipFlip(horizontal = true)
        vm.toggleClipFlip(horizontal = false)
        vm.setClipOpacity(0.45f)

        val updatedClip = repo.currentProject.value.findClip(firstClip.id)!!
        assertTrue(updatedClip.baseTransform.flipX)
        assertTrue(updatedClip.baseTransform.flipY)
        assertEquals(0.45f, updatedClip.baseTransform.opacity, 0.01f)

        val eval = KeyframeEvaluator.evaluateClipTransform(updatedClip, updatedClip.startTimeMs)
        assertTrue(eval.flipX)
        assertTrue(eval.flipY)
        assertEquals(0.45f, eval.opacity, 0.01f)

        val json = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(repo.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(json)!!
        val decodedClip = decoded.findClip(firstClip.id)!!
        assertTrue(decodedClip.baseTransform.flipX)
        assertTrue(decodedClip.baseTransform.flipY)

        assertTrue(mainTrack.isVisible)
        vm.toggleTrackVisibility(mainTrack.id)
        assertFalse(repo.currentProject.value.tracks.first { it.id == mainTrack.id }.isVisible)
        vm.toggleTrackVisibility(mainTrack.id)
        assertTrue(repo.currentProject.value.tracks.first { it.id == mainTrack.id }.isVisible)
    }

    @Test
    fun testUnlimitedTransformValuesPositionScaleAndMultiTurnRotation() {
        val repo = ProjectRepository(seedSampleProjects = true)
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = repo.currentProject.value.tracks.first().clips.first()
        vm.selectClip(clip.id)
        vm.seek(clip.startTimeMs)

        // Large coordinates well beyond old ±500px bounds
        vm.setMovePosition(4200f, -3100f, 2500f)
        // Large scale well beyond old 5x cap
        vm.setScaleValues(14.5f, 18.25f)
        // Multi-turn rotation well beyond old ±360° bounds
        vm.setRotationValue(1080f)
        vm.adjustRotationDelta(360f)

        val evaluated = KeyframeEvaluator.evaluateClipTransform(
            repo.currentProject.value.findClip(clip.id)!!,
            clip.startTimeMs
        )
        assertEquals(4200f, evaluated.positionX, 0.01f)
        assertEquals(-3100f, evaluated.positionY, 0.01f)
        assertEquals(2500f, evaluated.positionZ, 0.01f)
        assertEquals(14.5f, evaluated.scaleX, 0.01f)
        assertEquals(18.25f, evaluated.scaleY, 0.01f)
        assertEquals(1440f, evaluated.rotation, 0.01f)

        // World transform with scale > 12x should remain unclamped
        val worldEval = KeyframeEvaluator.evaluateClipWorldTransform(
            repo.currentProject.value.findClip(clip.id)!!,
            repo.currentProject.value,
            clip.startTimeMs
        )
        assertEquals(14.5f, worldEval.scaleX, 0.01f)
        assertEquals(18.25f, worldEval.scaleY, 0.01f)

        // Negative multi-turn rotation + delta adjustments remain unclamped
        vm.setRotationValue(-720f)
        vm.adjustMoveDelta(1000f, -500f, null)
        val afterDelta = KeyframeEvaluator.evaluateClipTransform(
            repo.currentProject.value.findClip(clip.id)!!,
            clip.startTimeMs
        )
        assertEquals(5200f, afterDelta.positionX, 0.01f)
        assertEquals(-3600f, afterDelta.positionY, 0.01f)
        assertEquals(-720f, afterDelta.rotation, 0.01f)
    }

    @Test
    fun testThemedTrackColorsMatchMonochromeLightAndCustomPalettes() {
        val monoPalette = com.kidgamer0022.supernova.ui.theme.paletteForPreset(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MONOCHROME)
        val lightPalette = com.kidgamer0022.supernova.ui.theme.paletteForPreset(com.kidgamer0022.supernova.ui.theme.AppThemePreset.MINIMAL_LIGHT)
        val customBright = com.kidgamer0022.supernova.ui.theme.paletteForCustomTheme(
            com.kidgamer0022.supernova.ui.theme.CustomThemeDefinition(
                id = "bright_paper_test",
                name = "Bright Paper",
                isLight = true,
                backgroundHex = 0xFFF8FAFC,
                surfaceHex = 0xFFFFFFFF,
                accentPrimaryHex = 0xFF0EA5E9,
                accentSecondaryHex = 0xFF8B5CF6,
                accentTertiaryHex = 0xFFF59E0B
            )
        )

        com.kidgamer0022.supernova.model.TrackType.entries.forEach { trackType ->
            val monoFill = com.kidgamer0022.supernova.ui.theme.themedTrackColor(trackType, monoPalette)
            assertEquals(monoFill.red, monoFill.green, 0.001f)
            assertEquals(monoFill.green, monoFill.blue, 0.001f)
            assertEquals(
                androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                com.kidgamer0022.supernova.ui.theme.contrastForegroundFor(monoFill)
            )
            val monoStroke = com.kidgamer0022.supernova.ui.theme.themedTrackStrokeColor(trackType, monoPalette)
            assertEquals(monoStroke.red, monoStroke.green, 0.001f)

            val lightFill = com.kidgamer0022.supernova.ui.theme.themedTrackColor(trackType, lightPalette)
            assertEquals(
                androidx.compose.ui.graphics.Color(0xFF0A0F18),
                com.kidgamer0022.supernova.ui.theme.contrastForegroundFor(lightFill)
            )
            val lightStroke = com.kidgamer0022.supernova.ui.theme.themedTrackStrokeColor(trackType, lightPalette)
            assertTrue(lightStroke != lightFill)

            val customFill = com.kidgamer0022.supernova.ui.theme.themedTrackColor(trackType, customBright)
            assertEquals(
                androidx.compose.ui.graphics.Color(0xFF0A0F18),
                com.kidgamer0022.supernova.ui.theme.contrastForegroundFor(customFill)
            )
            assertTrue(customFill != monoFill)
        }
    }

    @Test
    fun testAiColorizeDialogStateToggleClearsFeedback() {
        val repo = ProjectRepository(seedSampleProjects = true)
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        assertFalse(vm.showAiColorizeDialog.value)

        vm.setShowAiColorizeDialog(true)
        assertTrue(vm.showAiColorizeDialog.value)

        vm.setShowAiColorizeDialog(false)
        assertFalse(vm.showAiColorizeDialog.value)
        assertNull(vm.aiStatusMessage.value)
        assertNull(vm.aiSuccessFeedback.value)
    }

    @Test
    fun testEffectCompositorTransformsOpticalBlurRgbSplitAndGlitchSlices() {
        val shakeFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.CAMERA_SHAKE,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.CAMERA_SHAKE,
            intensity = 0.8f,
            paramA = 0.7f,
            paramC = 0.5f
        )
        val shakeMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(shakeFx),
            clipLocalMs = 350L,
            globalTimeMs = 350L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(shakeMod.scaleXMult > 1.04f)
        assertTrue(shakeMod.scaleYMult > 1.04f)
        assertTrue(kotlin.math.abs(shakeMod.offsetX) > 0.1f || kotlin.math.abs(shakeMod.offsetY) > 0.1f)
        assertTrue(shakeMod.hasTransformModulation)

        val zoomFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.ZOOM_PULSE,
            intensity = 0.9f,
            paramA = 0.8f,
            paramC = 0.6f,
            variantEnabled = true
        )
        val zoomMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(zoomFx),
            clipLocalMs = 560L,
            globalTimeMs = 560L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(zoomMod.scaleXMult > 1.02f)

        val blurFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.MOTION_BLUR,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.GAUSSIAN_BLUR,
            intensity = 0.75f,
            paramA = 0.8f
        )
        val blurMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(blurFx),
            clipLocalMs = 200L,
            globalTimeMs = 200L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(blurMod.blurPassRadiusPx > 1f)
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.GAUSSIAN_BLUR, blurMod.blurKernelMode)

        val ortonFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.GLOW,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.ORTON_DIFFUSION,
            intensity = 0.8f,
            paramA = 0.7f,
            paramC = 0.6f
        )
        val ortonMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(ortonFx),
            clipLocalMs = 200L,
            globalTimeMs = 200L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(ortonMod.bloomIntensity > 0.3f)
        assertTrue(ortonMod.blurPassRadiusPx > 1f)
        assertNotNull(ortonMod.combinedColorMatrix)

        val motionFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.MOTION_BLUR,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.MOTION_BLUR,
            intensity = 0.8f,
            paramA = 0.6f
        )
        val motionMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(motionFx),
            clipLocalMs = 200L,
            globalTimeMs = 200L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(motionMod.motionBlurDistancePx > 2f)

        val radialFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.MOTION_BLUR,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.RADIAL_BLUR,
            intensity = 0.8f,
            paramA = 0.7f
        )
        val radialMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(radialFx),
            clipLocalMs = 200L,
            globalTimeMs = 200L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(radialMod.radialBlurZoomStrength > 0.01f)

        val rgbFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.CHROMATIC_ABERRATION,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.CHROMATIC_ABERRATION,
            intensity = 0.8f,
            paramA = 0.7f
        )
        val rgbMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(rgbFx),
            clipLocalMs = 200L,
            globalTimeMs = 200L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(rgbMod.rgbSplitPx > 1f)

        val vhsFx = com.kidgamer0022.supernova.model.VideoEffect(
            type = com.kidgamer0022.supernova.model.EffectType.CHROMATIC_ABERRATION,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.VHS_TRACKING,
            intensity = 0.8f,
            paramA = 0.7f
        )
        val vhsMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(vhsFx),
            clipLocalMs = 250L,
            globalTimeMs = 250L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(vhsMod.glitchSlices.isNotEmpty())
        assertTrue(vhsMod.rgbSplitPx > 1f)

        // Disabled or out-of-window effects produce no modulation
        val disabledMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(shakeFx.copy(isEnabled = false), vhsFx.copy(startOffsetMs = 2000L)),
            clipLocalMs = 300L,
            globalTimeMs = 300L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertFalse(disabledMod.hasTransformModulation)
        assertEquals(0f, disabledMod.blurPassRadiusPx, 0.001f)
        assertEquals(0f, disabledMod.rgbSplitPx, 0.001f)
        assertTrue(disabledMod.glitchSlices.isEmpty())
    }

    @Test
    fun testEffectCompositorColorMatricesForOpticalFilters() {
        val kernels = listOf(
            com.kidgamer0022.supernova.model.EffectKernel.SHARPEN_CLARITY,
            com.kidgamer0022.supernova.model.EffectKernel.NIGHT_VISION,
            com.kidgamer0022.supernova.model.EffectKernel.THERMAL_HEAT,
            com.kidgamer0022.supernova.model.EffectKernel.DUOTONE_GRADE,
            com.kidgamer0022.supernova.model.EffectKernel.SOLARIZE_INVERT
        )
        val matrices = kernels.map { k ->
            val fx = com.kidgamer0022.supernova.model.VideoEffect(
                type = k.toLegacyEffectType(),
                kernel = k,
                intensity = 1.0f,
                paramA = 0.8f,
                colorHex = 0xFFFF9922L,
                secondaryColorHex = 0xFF102048L,
                supportsSecondaryColor = true,
                variantEnabled = (k == com.kidgamer0022.supernova.model.EffectKernel.SOLARIZE_INVERT)
            )
            val mod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
                effects = listOf(fx),
                clipLocalMs = 400L,
                globalTimeMs = 400L,
                canvasW = 1080f,
                canvasH = 1920f,
                scaleRef = 1.0f
            )
            assertNotNull("Expected matrix for $k", mod.combinedColorMatrix)
            assertEquals(20, mod.combinedColorMatrix!!.size)
            mod.combinedColorMatrix!!
        }

        // Night Vision emphasizes green luminance gain over red/blue
        val nvg = matrices[1]
        assertTrue(nvg[6] > nvg[0])
        assertTrue(nvg[6] > nvg[12])

        // Full-mix inverted Solarize matrix negates diagonal scale factors and offsets by +255
        val solar = matrices[4]
        assertTrue(solar[0] < -0.9f)
        assertTrue(solar[4] > 240f)

        val redIso = com.kidgamer0022.supernova.engine.EffectCompositor.createChannelIsolationMatrix(1f, 0f, 0f)
        assertEquals(1f, redIso[0], 0.001f)
        assertEquals(0f, redIso[6], 0.001f)
        assertEquals(0f, redIso[12], 0.001f)

        val combined = com.kidgamer0022.supernova.engine.EffectCompositor.combineColorMatrices(matrices[0], redIso)
        assertNotNull(combined)
        assertEquals(20, combined!!.size)
        assertEquals(0f, combined[6], 0.001f)
        assertEquals(0f, combined[12], 0.001f)
    }

    @Test
    fun testMediaLibraryPermissionSnapshotAndManifestDeclarations() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val pkgInfo = app.packageManager.getPackageInfo(
            app.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(android.Manifest.permission.READ_MEDIA_IMAGES in requested)
        assertTrue(android.Manifest.permission.READ_MEDIA_VIDEO in requested)
        assertTrue(android.Manifest.permission.READ_MEDIA_AUDIO in requested)
        assertTrue(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED in requested)

        assertEquals(
            listOf(
                android.Manifest.permission.READ_MEDIA_IMAGES,
                android.Manifest.permission.READ_MEDIA_VIDEO,
                android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ),
            com.kidgamer0022.supernova.util.MediaPermissionHelper.getVisualMediaPermissionsForSdk(34)
        )
        assertEquals(
            listOf(
                android.Manifest.permission.READ_MEDIA_IMAGES,
                android.Manifest.permission.READ_MEDIA_VIDEO
            ),
            com.kidgamer0022.supernova.util.MediaPermissionHelper.getVisualMediaPermissionsForSdk(33)
        )
        assertEquals(
            listOf(android.Manifest.permission.READ_EXTERNAL_STORAGE),
            com.kidgamer0022.supernova.util.MediaPermissionHelper.getVisualMediaPermissionsForSdk(32)
        )
        assertEquals(
            listOf(android.Manifest.permission.READ_MEDIA_AUDIO),
            com.kidgamer0022.supernova.util.MediaPermissionHelper.getAudioLibraryPermissionsForSdk(33)
        )
        assertEquals(
            listOf(android.Manifest.permission.READ_EXTERNAL_STORAGE),
            com.kidgamer0022.supernova.util.MediaPermissionHelper.getAudioLibraryPermissionsForSdk(32)
        )

        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val helper = com.kidgamer0022.supernova.util.MediaPermissionHelper(app)

        shadowApp.denyPermissions(
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            android.Manifest.permission.READ_MEDIA_AUDIO
        )
        val deniedSnap = helper.evaluateMediaLibrary()
        assertFalse(deniedSnap.hasAnyVisualMediaAccess)
        assertFalse(deniedSnap.hasAudioLibraryAccess)
        assertFalse(deniedSnap.hasAllMediaAccess)

        shadowApp.grantPermissions(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        val partialSnap = helper.evaluateMediaLibrary()
        assertTrue(partialSnap.hasPartialVisualMediaAccess)
        assertTrue(partialSnap.hasAnyVisualMediaAccess)
        assertFalse(partialSnap.hasFullVisualMediaAccess)

        shadowApp.grantPermissions(
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_AUDIO
        )
        val fullSnap = helper.evaluateMediaLibrary()
        assertTrue(fullSnap.hasFullVisualMediaAccess)
        assertTrue(fullSnap.hasAudioLibraryAccess)
        assertTrue(fullSnap.hasAllMediaAccess)
        assertTrue(fullSnap.missingVisualPermissions.isEmpty())
        assertTrue(fullSnap.missingAudioPermissions.isEmpty())
    }

    @Test
    fun testExpanded3DMeshCatalogAndNonUniformTransforms() {
        assertEquals(16, com.kidgamer0022.supernova.model.Primitive3DShape.entries.size)
        assertEquals(24, com.kidgamer0022.supernova.model.Library3DModel.entries.size)

        com.kidgamer0022.supernova.model.Primitive3DShape.entries.forEach { shape ->
            val mesh = com.kidgamer0022.supernova.engine.Mesh3DParser.buildPrimitiveMesh(shape, 0.45f)
            assertTrue("Expected vertices for $shape", mesh.vertices.isNotEmpty())
            assertTrue("Expected faces for $shape", mesh.faces.isNotEmpty())
            assertTrue("Expected finite vertices for $shape", mesh.vertices.all { it.x.isFinite() && it.y.isFinite() && it.z.isFinite() })
            assertTrue("Valid face indices for $shape", mesh.faces.all {
                it.i0 in mesh.vertices.indices && it.i1 in mesh.vertices.indices && it.i2 in mesh.vertices.indices
            })
        }

        com.kidgamer0022.supernova.model.Library3DModel.entries.forEach { libModel ->
            val mesh = com.kidgamer0022.supernova.engine.Mesh3DParser.buildLibraryMesh(libModel, 0.45f)
            assertTrue("Expected vertices for $libModel", mesh.vertices.isNotEmpty())
            assertTrue("Expected faces for $libModel", mesh.faces.isNotEmpty())
            assertTrue("Expected finite vertices for $libModel", mesh.vertices.all { it.x.isFinite() && it.y.isFinite() && it.z.isFinite() })
            assertTrue("Valid face indices for $libModel", mesh.faces.all {
                it.i0 in mesh.vertices.indices && it.i1 in mesh.vertices.indices && it.i2 in mesh.vertices.indices
            })
        }

        val base = com.kidgamer0022.supernova.model.Model3DConfig(
            source = com.kidgamer0022.supernova.model.Model3DSource.PRIMITIVE,
            primitiveShape = com.kidgamer0022.supernova.model.Primitive3DShape.STAR_3D,
            materialColorHex = 0xFFFF3D9AL,
            edgeColorHex = 0xFF00E5FFL
        )
        val kfs = listOf(
            com.kidgamer0022.supernova.model.Keyframe3DEntry(
                timeMs = 0L,
                posX = -2.0f,
                posY = -1.5f,
                depthZ = -1.0f,
                rotationX = -270f,
                rotationY = -180f,
                rotationZ = -360f,
                modelScale = 0.5f,
                scaleX = 0.6f,
                scaleY = 1.0f,
                scaleZ = 1.4f,
                easingLabel = "Linear"
            ),
            com.kidgamer0022.supernova.model.Keyframe3DEntry(
                timeMs = 1000L,
                posX = 2.0f,
                posY = 1.5f,
                depthZ = 3.0f,
                rotationX = 270f,
                rotationY = 180f,
                rotationZ = 360f,
                modelScale = 2.5f,
                scaleX = 1.8f,
                scaleY = 2.2f,
                scaleZ = 0.8f,
                easingLabel = "Linear"
            )
        )
        val mid = com.kidgamer0022.supernova.model.Studio3DAnimationEvaluator.evaluateAt(base, kfs, 500L)
        assertEquals(0.0f, mid.posX, 0.01f)
        assertEquals(0.0f, mid.posY, 0.01f)
        assertEquals(1.0f, mid.depthZ, 0.01f)
        assertEquals(0.0f, mid.rotationX, 0.01f)
        assertEquals(0.0f, mid.rotationZ, 0.01f)
        assertEquals(1.5f, mid.modelScale, 0.01f)
        assertEquals(1.2f, mid.scaleX, 0.01f)
        assertEquals(1.6f, mid.scaleY, 0.01f)
        assertEquals(1.1f, mid.scaleZ, 0.01f)
    }

    @Test
    fun testStudio3DMultiObjectSceneStoreAndCodecRoundTrip() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        com.kidgamer0022.supernova.data.Studio3DObjectStore.clearAll(app)

        val objA = com.kidgamer0022.supernova.model.Studio3DSceneObject(
            id = "obj_a",
            name = "Hero Fighter",
            config = com.kidgamer0022.supernova.model.Model3DConfig(
                source = com.kidgamer0022.supernova.model.Model3DSource.LIBRARY_MODEL,
                libraryModel = com.kidgamer0022.supernova.model.Library3DModel.SPACESHIP_FIGHTER,
                posX = -1.4f,
                posY = 0.8f,
                depthZ = 1.5f,
                rotationX = 240f,
                rotationY = -300f,
                rotationZ = 45f,
                modelScale = 1.8f,
                scaleX = 1.45f,
                scaleY = 0.85f,
                scaleZ = 1.25f,
                materialColorHex = 0xFFFF2E63L,
                edgeColorHex = 0xFF00F5D4L
            ),
            isVisible = true
        )
        val objB = com.kidgamer0022.supernova.model.Studio3DSceneObject(
            id = "obj_b",
            name = "Gold Star",
            config = com.kidgamer0022.supernova.model.Model3DConfig(
                source = com.kidgamer0022.supernova.model.Model3DSource.PRIMITIVE,
                primitiveShape = com.kidgamer0022.supernova.model.Primitive3DShape.STAR_3D,
                posX = 1.2f,
                posY = -0.6f,
                materialColorHex = 0xFFFFD600L,
                edgeColorHex = 0xFFFFFFFFL
            ),
            isVisible = false
        )

        val saved = com.kidgamer0022.supernova.data.Studio3DObjectStore.saveCreation(
            context = app,
            name = "Dual Ship Scene",
            config = objA.config,
            durationMs = 6000L,
            sceneObjects = listOf(objA, objB)
        )
        com.kidgamer0022.supernova.data.Studio3DObjectStore.initialize(app, forceReload = true)
        val reloaded = com.kidgamer0022.supernova.data.Studio3DObjectStore.creations.value.firstOrNull { it.id == saved.id }
        assertNotNull(reloaded)
        assertEquals(2, reloaded!!.sceneObjects.size)
        assertEquals(1.45f, reloaded.sceneObjects[0].config.scaleX, 0.001f)
        assertEquals(0.85f, reloaded.sceneObjects[0].config.scaleY, 0.001f)
        assertEquals(1.25f, reloaded.sceneObjects[0].config.scaleZ, 0.001f)
        assertEquals(0xFF00F5D4L, reloaded.sceneObjects[0].config.edgeColorHex)
        assertFalse(reloaded.sceneObjects[1].isVisible)

        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_3d_roundtrip",
            trackId = "track_3d",
            title = "Dual Ship Layer",
            type = com.kidgamer0022.supernova.model.ClipType.MODEL_3D,
            durationMs = 5000L,
            startTimeMs = 0L,
            model3dConfig = objA.config
        )
        val track = com.kidgamer0022.supernova.model.Track(
            id = "track_3d",
            name = "3D Overlay",
            type = com.kidgamer0022.supernova.model.TrackType.OVERLAY,
            clips = listOf(clip)
        )
        val project = com.kidgamer0022.supernova.model.Project(
            id = "proj_3d_test",
            title = "3D Roundtrip",
            tracks = listOf(track)
        )
        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(project)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        val decodedClip = decoded.findClip("clip_3d_roundtrip")!!
        assertNotNull(decodedClip.model3dConfig)
        assertEquals(1.45f, decodedClip.model3dConfig!!.scaleX, 0.001f)
        assertEquals(0.85f, decodedClip.model3dConfig!!.scaleY, 0.001f)
        assertEquals(1.25f, decodedClip.model3dConfig!!.scaleZ, 0.001f)
        assertEquals(0xFF00F5D4L, decodedClip.model3dConfig!!.edgeColorHex)
        assertEquals(0xFFFF2E63L, decodedClip.model3dConfig!!.materialColorHex)
    }

    @Test
    fun testVideoEffectMotionCurvePlaybackModeAndJsonRoundTrip() {
        val fx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_curve_mode",
            type = com.kidgamer0022.supernova.model.EffectType.CAMERA_SHAKE,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.CAMERA_SHAKE,
            intensity = 0.8f,
            speed = 1.2f,
            startOffsetMs = 0L,
            durationMs = 2000L,
            motionCurve = "Ease In",
            playbackMode = "Ping Pong"
        )
        assertEquals(0f, fx.applyCurve(0f), 0.001f)
        assertEquals(0.125f, fx.applyCurve(0.5f), 0.001f)
        assertEquals(1f, fx.applyCurve(1f), 0.001f)

        val onceFx = fx.copy(playbackMode = "Once", motionCurve = "Linear")
        assertEquals(0.5f, onceFx.applyCurve(0.5f), 0.001f)

        val modPingPong = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(fx),
            clipLocalMs = 800L,
            globalTimeMs = 800L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(modPingPong.hasTransformModulation)

        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_fx_opts",
            trackId = "track_main",
            title = "FX Clip",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            durationMs = 5000L,
            startTimeMs = 0L,
            effects = listOf(fx)
        )
        val project = com.kidgamer0022.supernova.model.Project(
            id = "proj_fx_opts",
            title = "Effect Options Roundtrip",
            tracks = listOf(
                com.kidgamer0022.supernova.model.Track(
                    id = "track_main",
                    name = "Main",
                    type = com.kidgamer0022.supernova.model.TrackType.OVERLAY,
                    clips = listOf(clip)
                )
            )
        )
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(
            com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(project)
        )!!
        val decodedFx = decoded.findClip("clip_fx_opts")!!.effects.first()
        assertEquals("Ease In", decodedFx.motionCurve)
        assertEquals("Ping Pong", decodedFx.playbackMode)
    }

    @Test
    fun testSixtyThreeFontsRegistryAndResources() {
        val entries = com.kidgamer0022.supernova.model.TextFontChoice.entries
        assertTrue("Expected at least 63 font choices", entries.size >= 63)

        val systemChoices = setOf(
            com.kidgamer0022.supernova.model.TextFontChoice.SYSTEM_SANS,
            com.kidgamer0022.supernova.model.TextFontChoice.SYSTEM_SERIF,
            com.kidgamer0022.supernova.model.TextFontChoice.SYSTEM_MONO
        )
        entries.forEach { font ->
            val resId = com.kidgamer0022.supernova.ui.components.TextStyleRegistry.fontResourceId(font)
            if (font in systemChoices) {
                assertNull(resId)
            } else {
                assertNotNull("Expected bundled font resource for ${font.name}", resId)
            }
        }

        val categories = entries.map { it.category }.toSet()
        assertTrue(categories.containsAll(listOf("Sans", "Display", "Serif", "Mono", "Script")))
    }

    @Test
    fun test3DTextFontCodecStoreAndMeshBuilder() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        com.kidgamer0022.supernova.data.Studio3DObjectStore.clearAll(app)

        val cfg = com.kidgamer0022.supernova.model.Model3DConfig(
            source = com.kidgamer0022.supernova.model.Model3DSource.EXTRUDED_TEXT,
            extrudedText = "SUPERNOVA",
            fontChoice = com.kidgamer0022.supernova.model.TextFontChoice.ORBITRON,
            extrusionDepth = 0.55f,
            materialColorHex = 0xFFFF2E93L
        )
        val saved = com.kidgamer0022.supernova.data.Studio3DObjectStore.saveCreation(
            context = app,
            name = "3D Orbitron Title",
            config = cfg
        )
        com.kidgamer0022.supernova.data.Studio3DObjectStore.initialize(app, forceReload = true)
        val reloaded = com.kidgamer0022.supernova.data.Studio3DObjectStore.creations.value.firstOrNull { it.id == saved.id }
        assertNotNull(reloaded)
        assertEquals(com.kidgamer0022.supernova.model.TextFontChoice.ORBITRON, reloaded!!.config.fontChoice)

        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_3d_text_font",
            trackId = "track_3d",
            title = "3D Text",
            type = com.kidgamer0022.supernova.model.ClipType.MODEL_3D,
            durationMs = 4000L,
            startTimeMs = 0L,
            model3dConfig = cfg
        )
        val project = com.kidgamer0022.supernova.model.Project(
            id = "proj_3d_font",
            title = "3D Text Font Test",
            tracks = listOf(
                com.kidgamer0022.supernova.model.Track(
                    id = "track_3d",
                    name = "Overlay",
                    type = com.kidgamer0022.supernova.model.TrackType.OVERLAY,
                    clips = listOf(clip)
                )
            )
        )
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(
            com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(project)
        )!!
        assertEquals(
            com.kidgamer0022.supernova.model.TextFontChoice.ORBITRON,
            decoded.findClip("clip_3d_text_font")?.model3dConfig?.fontChoice
        )

        val mesh = com.kidgamer0022.supernova.engine.Mesh3DParser.getOrBuildMesh(app, cfg, cfg.extrusionDepth)
        assertTrue(mesh.vertices.isNotEmpty())
        assertTrue(mesh.faces.isNotEmpty())
    }

    @Test
    fun testShapeColorCustomizationUpdateAndRoundTrip() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val shapeClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "shape_custom_1",
            trackId = "",
            title = "Custom Star",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            colorHex = 0xFF00E5FF,
            startTimeMs = 0L,
            durationMs = 4000L,
            shapeConfig = com.kidgamer0022.supernova.model.ShapeConfig(
                type = com.kidgamer0022.supernova.model.ShapeType.STAR,
                fillColor = 0xFF00E5FF,
                strokeColor = 0xFFFFFFFF,
                strokeWidth = 6f
            )
        )
        vm.addClip(shapeClip)

        val updatedShape = com.kidgamer0022.supernova.model.ShapeConfig(
            type = com.kidgamer0022.supernova.model.ShapeType.HEXAGON,
            fillColor = 0xFFFF2E93,
            strokeColor = 0xFFFFD600,
            strokeWidth = 10f,
            cornerRadius = 18f
        )
        vm.updateShapeConfig("shape_custom_1", updatedShape)
        vm.updateClipBlendMode("shape_custom_1", com.kidgamer0022.supernova.model.ClipBlendMode.SCREEN)

        val loaded = vm.currentProject.value.findClip("shape_custom_1")!!
        assertEquals(com.kidgamer0022.supernova.model.ShapeType.HEXAGON, loaded.shapeConfig?.type)
        assertEquals(0xFFFF2E93, loaded.shapeConfig?.fillColor)
        assertEquals(0xFFFFD600, loaded.shapeConfig?.strokeColor)
        assertEquals(10f, loaded.shapeConfig?.strokeWidth ?: 0f, 0.01f)
        assertEquals(0xFFFF2E93, loaded.colorHex)
        assertEquals(com.kidgamer0022.supernova.model.ClipBlendMode.SCREEN, loaded.blendMode)

        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(
            com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        )!!
        val decodedShape = decoded.findClip("shape_custom_1")!!
        assertEquals(0xFFFF2E93, decodedShape.shapeConfig?.fillColor)
        assertEquals(0xFFFFD600, decodedShape.shapeConfig?.strokeColor)
        assertEquals(com.kidgamer0022.supernova.model.ClipBlendMode.SCREEN, decodedShape.blendMode)
    }

    @Test
    fun testLightTypeColorAndBlendingCustomizationRoundTrip() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        vm.createQuickLightClip()
        val lightClip = vm.currentProject.value.tracks.flatMap { it.clips }
            .firstOrNull { it.type == com.kidgamer0022.supernova.model.ClipType.LIGHT }!!

        assertEquals(com.kidgamer0022.supernova.model.ClipBlendMode.ADD, lightClip.blendMode)

        val customLight = com.kidgamer0022.supernova.model.LightConfig(
            type = com.kidgamer0022.supernova.model.LightType.LIGHT_LEAK,
            colorHex = 0xFFD580FF,
            intensity = 1.75f,
            radius = 340f,
            angleDegrees = 25f,
            coneSpreadDegrees = 65f,
            feather = 0.6f,
            blendAdd = false
        )
        vm.updateLightConfig(lightClip.id, customLight)
        vm.updateClipBlendMode(lightClip.id, com.kidgamer0022.supernova.model.ClipBlendMode.OVERLAY)

        val loaded = vm.currentProject.value.findClip(lightClip.id)!!
        assertEquals(com.kidgamer0022.supernova.model.LightType.LIGHT_LEAK, loaded.lightConfig?.type)
        assertEquals(0xFFD580FF, loaded.lightConfig?.colorHex)
        assertEquals(0xFFD580FF, loaded.colorHex)
        assertEquals(com.kidgamer0022.supernova.model.ClipBlendMode.OVERLAY, loaded.blendMode)
        assertFalse(loaded.lightConfig?.blendAdd ?: true)

        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(
            com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        )!!
        val decodedLight = decoded.findClip(lightClip.id)!!
        assertEquals(com.kidgamer0022.supernova.model.LightType.LIGHT_LEAK, decodedLight.lightConfig?.type)
        assertEquals(0xFFD580FF, decodedLight.lightConfig?.colorHex)
        assertEquals(com.kidgamer0022.supernova.model.ClipBlendMode.OVERLAY, decodedLight.blendMode)
    }

    @Test
    fun testScalePositionLockAndZDepthLockBehavior() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        vm.createQuickLightClip()
        val firstClip = vm.currentProject.value.tracks.flatMap { it.clips }.first()
        vm.selectClip(firstClip.id)

        // 1. Z-Position lock is ON by default: Z Depth is ALWAYS adjustable, while X/Y position stays locked during Z adjustment
        assertTrue(vm.isZPositionLocked.value)
        vm.setMovePosition(45f, -30f, 320f, respectZPositionLock = true)
        val afterZLockedSet = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(0f, afterZLockedSet.baseTransform.positionX, 0.01f)
        assertEquals(0f, afterZLockedSet.baseTransform.positionY, 0.01f)
        assertEquals(320f, afterZLockedSet.baseTransform.positionZ, 0.01f)

        // Even delta adjustments with Z changes freeze X/Y when isZPositionLocked is ON
        vm.adjustMoveDelta(deltaX = 25f, deltaY = -18f, deltaZ = -40f, respectZPositionLock = true)
        val afterZLockedDelta = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(0f, afterZLockedDelta.baseTransform.positionX, 0.01f)
        assertEquals(0f, afterZLockedDelta.baseTransform.positionY, 0.01f)
        assertEquals(280f, afterZLockedDelta.baseTransform.positionZ, 0.01f)

        // When Z is not changing (dz = 0), X/Y move normally even while Z-position lock is ON
        vm.adjustMoveDelta(deltaX = 25f, deltaY = -15f, deltaZ = 0f, respectZPositionLock = true)
        val afterPureXyMove = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(25f, afterPureXyMove.baseTransform.positionX, 0.01f)
        assertEquals(-15f, afterPureXyMove.baseTransform.positionY, 0.01f)
        assertEquals(280f, afterPureXyMove.baseTransform.positionZ, 0.01f)

        // Unlock XY during Z adjustment and verify both XY and Z update together
        vm.toggleZPositionLock()
        assertFalse(vm.isZPositionLocked.value)
        vm.setMovePosition(45f, -30f, 240f, respectZPositionLock = true)
        val afterUnlockedSet = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(45f, afterUnlockedSet.baseTransform.positionX, 0.01f)
        assertEquals(-30f, afterUnlockedSet.baseTransform.positionY, 0.01f)
        assertEquals(240f, afterUnlockedSet.baseTransform.positionZ, 0.01f)

        // Reset move mode resets position back to 0
        vm.resetTransformPadMode(com.kidgamer0022.supernova.ui.components.TransformPadMode.MOVE)
        val afterReset = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(0f, afterReset.baseTransform.positionX, 0.01f)
        assertEquals(0f, afterReset.baseTransform.positionY, 0.01f)
        assertEquals(0f, afterReset.baseTransform.positionZ, 0.01f)

        // 2. Scale Position Lock blocks pan deltas while zooming
        assertFalse(vm.isScalePositionLocked.value)
        vm.toggleScalePositionLock()
        assertTrue(vm.isScalePositionLocked.value)
        vm.updateClipTransform(firstClip.id, panX = 120f, panY = -80f, zoom = 1.4f, rot = 0f)
        val afterLockedZoom = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(0f, afterLockedZoom.baseTransform.positionX, 0.01f)
        assertEquals(0f, afterLockedZoom.baseTransform.positionY, 0.01f)
        assertEquals(1.4f, afterLockedZoom.baseTransform.scaleX, 0.01f)

        // 3. Rotate Position Lock blocks pan deltas while rotating
        assertFalse(vm.isRotatePositionLocked.value)
        vm.toggleRotatePositionLock()
        assertTrue(vm.isRotatePositionLocked.value)
        vm.updateClipTransform(firstClip.id, panX = 95f, panY = 55f, zoom = 1.0f, rot = 32f)
        val afterLockedRotate = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(0f, afterLockedRotate.baseTransform.positionX, 0.01f)
        assertEquals(0f, afterLockedRotate.baseTransform.positionY, 0.01f)
        assertEquals(32f, afterLockedRotate.baseTransform.rotation, 0.01f)

        // When neither scaling nor rotating, panning still works normally
        vm.updateClipTransform(firstClip.id, panX = 60f, panY = 20f, zoom = 1.0f, rot = 0f)
        val afterPan = vm.currentProject.value.findClip(firstClip.id)!!
        assertEquals(60f, afterPan.baseTransform.positionX, 0.01f)
        assertEquals(20f, afterPan.baseTransform.positionY, 0.01f)
    }

    @Test
    fun testTransformInputModesAndAddSidePanelTools() {
        assertEquals(
            listOf(
                com.kidgamer0022.supernova.ui.components.TransformInputMode.SLIDER,
                com.kidgamer0022.supernova.ui.components.TransformInputMode.DRAG,
                com.kidgamer0022.supernova.ui.components.TransformInputMode.MOVEMENT
            ),
            com.kidgamer0022.supernova.ui.components.TransformInputMode.entries
        )
        assertTrue(com.kidgamer0022.supernova.ui.components.AddLayerTab.entries.contains(com.kidgamer0022.supernova.ui.components.AddLayerTab.GIFS))
        assertTrue(com.kidgamer0022.supernova.ui.components.AddSidePanelTool.entries.contains(com.kidgamer0022.supernova.ui.components.AddSidePanelTool.LIGHT_PICKER))
        assertTrue(com.kidgamer0022.supernova.ui.components.AddSidePanelTool.entries.contains(com.kidgamer0022.supernova.ui.components.AddSidePanelTool.ANIM_BG))

        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        vm.openAddLayerWithSideTool(com.kidgamer0022.supernova.ui.components.AddSidePanelTool.LIGHT_PICKER)
        assertTrue(vm.showAddLayerDialog.value)
        assertEquals(com.kidgamer0022.supernova.ui.components.AddSidePanelTool.LIGHT_PICKER, vm.initialAddSideTool.value)
        vm.setShowAddLayer(false)
        assertEquals(com.kidgamer0022.supernova.ui.components.AddSidePanelTool.NONE, vm.initialAddSideTool.value)
    }

    @Test
    fun testTwentyLightPresetsStudioFieldsAndJsonRoundTrip() {
        assertEquals(20, com.kidgamer0022.supernova.model.LightPresetStyle.entries.size)
        com.kidgamer0022.supernova.model.LightEasingCurve.entries.forEach { curve ->
            val v0 = curve.evaluate(0f)
            val v1 = curve.evaluate(1f)
            assertEquals(0f, v0, 0.05f)
            assertEquals(1f, v1, 0.05f)
        }

        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val studioLight = com.kidgamer0022.supernova.model.LightPresetStyle.STAR_NEON.toDefaultConfig(0xFF00E5FFL).copy(
            rays = 0.85f,
            glowAmount = 0.72f,
            falloff = 0.65f,
            blendAmount = 0.90f,
            positionAnchorIndex = 4,
            inAnimation = com.kidgamer0022.supernova.model.LightTransitionAnim.ZOOM_BLOOM,
            outAnimation = com.kidgamer0022.supernova.model.LightTransitionAnim.FADE_OUT,
            animDurationSec = 1.2f,
            curveType = com.kidgamer0022.supernova.model.LightEasingCurve.BOUNCE
        )
        vm.onAddLayerClipConfirmed(
            com.kidgamer0022.supernova.model.ClipItem(
                id = "light_studio_test",
                title = "Star Neon",
                type = com.kidgamer0022.supernova.model.ClipType.LIGHT,
                colorHex = studioLight.colorHex,
                startTimeMs = 0L,
                durationMs = 5000L,
                blendMode = com.kidgamer0022.supernova.model.ClipBlendMode.SCREEN,
                lightConfig = studioLight
            )
        )
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(
            com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        )!!
        val restored = decoded.findClip("light_studio_test")!!.lightConfig!!
        assertEquals(com.kidgamer0022.supernova.model.LightPresetStyle.STAR_NEON, restored.presetStyle)
        assertEquals(0.85f, restored.rays, 0.01f)
        assertEquals(0.72f, restored.glowAmount, 0.01f)
        assertEquals(0.65f, restored.falloff, 0.01f)
        assertEquals(0.90f, restored.blendAmount, 0.01f)
        assertEquals(4, restored.positionAnchorIndex)
        assertEquals(com.kidgamer0022.supernova.model.LightTransitionAnim.ZOOM_BLOOM, restored.inAnimation)
        assertEquals(com.kidgamer0022.supernova.model.LightEasingCurve.BOUNCE, restored.curveType)
    }

    @Test
    fun testGiphyDtoMappingAndKeyDetection() {
        val dtos = listOf(
            com.kidgamer0022.supernova.data.remote.GiphyGifDto(
                id = "abc123",
                title = "Neon Glow",
                username = "motionartist",
                images = com.kidgamer0022.supernova.data.remote.GiphyImagesDto(
                    fixedWidthSmall = com.kidgamer0022.supernova.data.remote.GiphyImageVariantDto(url = "https://media.giphy.com/small.gif", width = "100", height = "100"),
                    fixedWidth = com.kidgamer0022.supernova.data.remote.GiphyImageVariantDto(url = "https://media.giphy.com/fw.gif", width = "200", height = "200"),
                    fixedWidthStill = com.kidgamer0022.supernova.data.remote.GiphyImageVariantDto(url = "https://media.giphy.com/still.jpg", width = "200", height = "200")
                )
            ),
            com.kidgamer0022.supernova.data.remote.GiphyGifDto(id = "", title = "Invalid", images = null)
        )
        val mapped = com.kidgamer0022.supernova.data.remote.GiphyClient.mapDtosToItems(dtos, isSticker = true)
        assertEquals(1, mapped.size)
        assertEquals("abc123", mapped.first().id)
        assertTrue(mapped.first().isSticker)
        assertEquals("https://media.giphy.com/small.gif", mapped.first().previewGifUrl)
        assertEquals("https://media.giphy.com/fw.gif", mapped.first().fullGifUrl)

        val unconfiguredClient = com.kidgamer0022.supernova.data.remote.GiphyClient(apiKeyProvider = { "GIPHY_API_KEY_DEFAULT_VALUE" })
        assertFalse(unconfiguredClient.isApiKeyConfigured())
        val configuredClient = com.kidgamer0022.supernova.data.remote.GiphyClient(apiKeyProvider = { "real_test_key_123" })
        assertTrue(configuredClient.isApiKeyConfigured())
    }

    @Test
    fun testColorGradingOpacitySerializationPipelineAndSimpleDock() {
        val clipWithOpacity = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_op_1",
            trackId = "track_main",
            title = "Graded",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 4000L,
            colorGrading = com.kidgamer0022.supernova.model.ColorGradingSettings(opacity = 0.42f)
        )
        val proj = com.kidgamer0022.supernova.model.Project(
            id = "proj_op_test",
            title = "Opacity Test",
            tracks = listOf(
                com.kidgamer0022.supernova.model.Track(
                    id = "track_main",
                    name = "Main",
                    type = com.kidgamer0022.supernova.model.TrackType.MAIN_VIDEO,
                    clips = listOf(clipWithOpacity)
                )
            )
        )

        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(proj)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)
        assertNotNull(decoded)
        val decodedClip = decoded!!.findClip("clip_op_1")!!
        assertEquals(0.42f, decodedClip.colorGrading.opacity, 0.01f)

        // HardwareRenderPipeline applies colorGrading.opacity to effectiveAlpha and culls 0f opacity
        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()
        val plan = pipeline.buildFramePlan(decoded, currentTimeMs = 500L)
        assertEquals(1, plan.layers.size)
        assertEquals(0.42f, plan.layers.first().effectiveAlpha, 0.01f)

        val culledProj = decoded.copy(
            tracks = decoded.tracks.map { tr ->
                tr.copy(
                    clips = tr.clips.map { c ->
                        c.copy(colorGrading = c.colorGrading.copy(opacity = 0f))
                    }
                )
            }
        )
        val culledPlan = pipeline.buildFramePlan(culledProj, currentTimeMs = 500L)
        assertEquals(0, culledPlan.layers.size)

        // Simple mode dock keeps fewer clip options and places AI tools last
        val simpleDefault = com.kidgamer0022.supernova.ui.components.EditorDockOption.forSelectionState(
            hasSelectedClip = false,
            isSimpleMode = true
        )
        assertEquals(com.kidgamer0022.supernova.ui.components.EditorDockOption.CAPTIONS, simpleDefault.last())
        assertTrue(simpleDefault.contains(com.kidgamer0022.supernova.ui.components.EditorDockOption.TEXT))
        assertTrue(simpleDefault.contains(com.kidgamer0022.supernova.ui.components.EditorDockOption.AUDIO))
        assertTrue(simpleDefault.contains(com.kidgamer0022.supernova.ui.components.EditorDockOption.STICKERS))

        val simpleClip = com.kidgamer0022.supernova.ui.components.EditorDockOption.forSelectionState(
            hasSelectedClip = true,
            isSimpleMode = true
        )
        assertTrue(simpleClip.size < com.kidgamer0022.supernova.ui.components.EditorDockOption.forSelectionState(true, false).size)
        assertTrue(simpleClip.contains(com.kidgamer0022.supernova.ui.components.EditorDockOption.CLIP_DELETE))
        assertEquals(com.kidgamer0022.supernova.ui.components.EditorDockOption.REMOVE_BG, simpleClip.last())
    }

    @Test
    fun testColorGradingKeyframesEvaluateAcrossTimeAndRenderPipeline() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "grade_kf_clip",
            trackId = "",
            title = "Graded Shot",
            startTimeMs = 0L,
            durationMs = 4000L
        )
        vm.addClip(clip)
        vm.selectClip(clip.id)

        vm.seek(0L)
        vm.toggleKeyframeForProperty(AnimatableProperty.GRADE_EXPOSURE)
        vm.toggleKeyframeForProperty(AnimatableProperty.GRADE_OPACITY)

        vm.seek(2000L)
        vm.updateColorGrading(
            clip.colorGrading.copy(
                exposure = 1.4f,
                opacity = 0.4f
            )
        )

        val updatedClip = vm.currentProject.value.findClip(clip.id)!!
        assertEquals(2, updatedClip.keyframeTracks[AnimatableProperty.GRADE_EXPOSURE]?.keyframes?.size)
        assertEquals(2, updatedClip.keyframeTracks[AnimatableProperty.GRADE_OPACITY]?.keyframes?.size)

        val midGrade = com.kidgamer0022.supernova.engine.KeyframeEvaluator.evaluateColorGrading(
            updatedClip,
            vm.currentProject.value.masterColorGrading,
            1000L
        )
        assertEquals(0.7f, midGrade.exposure, 0.05f)
        assertEquals(0.7f, midGrade.opacity, 0.05f)

        val pipeline = com.kidgamer0022.supernova.engine.gpu.HardwareRenderPipeline()
        val midPlan = pipeline.buildFramePlan(vm.currentProject.value, 1000L)
        val midLayer = midPlan.layers.first { it.clip.id == clip.id }
        assertEquals(0.7f, midLayer.effectiveAlpha, 0.05f)
    }

    @Test
    fun testCameraRigFollowsPositionZoomAndZDepthPerspective() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        vm.createQuickCameraClip()
        val camClip = vm.currentProject.value.tracks.flatMap { it.clips }.first { it.type == com.kidgamer0022.supernova.model.ClipType.CAMERA }
        assertEquals(com.kidgamer0022.supernova.model.CameraMotionPreset.STATIC, camClip.cameraConfig?.motionPreset)

        // Moving Camera Rig via transform directly shifts & zooms active camera state
        vm.selectClip(camClip.id)
        vm.updateClipTransform(camClip.id, panX = 110f, panY = -55f, zoom = 1.5f, rot = 12f)
        vm.adjustMoveDelta(deltaX = 0f, deltaY = 0f, deltaZ = 150f, respectZPositionLock = true)

        val camCloser = com.kidgamer0022.supernova.engine.KeyframeEvaluator.evaluateActiveCameraTransform(
            vm.currentProject.value,
            currentTimeMs = 500L
        )
        assertTrue(camCloser.isActive)
        assertEquals(110f, camCloser.panX, 0.1f)
        assertEquals(-55f, camCloser.panY, 0.1f)
        assertEquals(12f, camCloser.rollDegrees, 0.1f)
        assertTrue("Expected camera zoom > 1.5 with positive Z forward push, got ${camCloser.zoom}", camCloser.zoom > 1.5f)

        vm.adjustMoveDelta(deltaX = 0f, deltaY = 0f, deltaZ = -300f, respectZPositionLock = true)
        val camFurther = com.kidgamer0022.supernova.engine.KeyframeEvaluator.evaluateActiveCameraTransform(
            vm.currentProject.value,
            currentTimeMs = 500L
        )
        assertTrue("Expected camera zoom < 1.5 with negative Z pull-back, got ${camFurther.zoom}", camFurther.zoom < 1.5f)
    }

    @Test
    fun testMultipleStackedEffectsPreserveBlurBloomAndMotionBlur() {
        val blurPreset = com.kidgamer0022.supernova.data.EffectCatalog.allPresets.first { it.kernel == com.kidgamer0022.supernova.model.EffectKernel.GAUSSIAN_BLUR }
        val glowPreset = com.kidgamer0022.supernova.data.EffectCatalog.allPresets.first { it.kernel == com.kidgamer0022.supernova.model.EffectKernel.GLOW }
        val motionPreset = com.kidgamer0022.supernova.data.EffectCatalog.allPresets.first { it.kernel == com.kidgamer0022.supernova.model.EffectKernel.MOTION_BLUR }

        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "multi_fx_clip",
            trackId = "",
            title = "Multi FX",
            startTimeMs = 0L,
            durationMs = 3000L
        )
        vm.addClip(clip)
        vm.selectClip(clip.id)
        vm.addEffectPreset(blurPreset)
        vm.addEffectPreset(glowPreset)
        vm.addEffectPreset(motionPreset)
        vm.addEffectPreset(motionPreset)

        val updated = vm.currentProject.value.findClip(clip.id)!!
        assertEquals(4, updated.effects.size)

        val mod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = updated.effects,
            clipLocalMs = 500L,
            globalTimeMs = 500L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1f
        )
        assertTrue(mod.blurPassRadiusPx > 0.6f)
        assertTrue(mod.bloomIntensity > 0.01f)
        assertTrue(mod.bloomRadiusPx > 2.0f)
        assertEquals(2, mod.motionBlurPasses.size)
    }

    @Test
    fun testDepth3dExtrudeEffectControlsEvaluationAndJsonRoundtrip() {
        val preset = com.kidgamer0022.supernova.data.EffectCatalog.allPresets.first { it.kernel == com.kidgamer0022.supernova.model.EffectKernel.DEPTH_3D_EXTRUDE }
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "depth_3d_clip",
            trackId = "",
            title = "Poster 2D",
            startTimeMs = 0L,
            durationMs = 3000L
        )
        vm.addClip(clip)
        vm.selectClip(clip.id)
        vm.addEffectPreset(preset)

        val fx = vm.currentProject.value.findClip(clip.id)!!.effects.single()
        val tuned = fx.copy(
            depthTiltX = -18f,
            depthTiltY = 26f,
            depthExtrusion = 0.85f,
            depthSlices = 18,
            depthPerspective = 0.72f,
            depthRimLight = 0.9f,
            depthShadowStrength = 0.8f,
            depthAutoOrbit = true
        )
        vm.updateEffect(tuned)

        val evaluatedClip = vm.currentProject.value.findClip(clip.id)!!
        val mod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = evaluatedClip.effects,
            clipLocalMs = 1000L,
            globalTimeMs = 1000L,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1f
        )
        assertNotNull(mod.depth3d)
        assertTrue(mod.depth3d!!.extrusion > 0.3f)
        assertEquals(18, mod.depth3d!!.slices)
        assertEquals(0.72f, mod.depth3d!!.perspective, 0.01f)
        assertTrue(mod.depth3d!!.rimLight > 0.4f)
        assertEquals(0.8f, mod.depth3d!!.shadowStrength, 0.01f)

        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        val decodedFx = decoded.findClip(clip.id)!!.effects.single()
        assertEquals(-18f, decodedFx.depthTiltX, 0.01f)
        assertEquals(26f, decodedFx.depthTiltY, 0.01f)
        assertEquals(18, decodedFx.depthSlices)
        assertTrue(decodedFx.depthAutoOrbit)
    }

    @Test
    fun testPositionLocksHoldAcrossMultiTouchSubDegreeRotateAndZDepth() {
        val repo = ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "lock_invariant_clip",
            trackId = "",
            title = "Locked Layer",
            startTimeMs = 0L,
            durationMs = 3000L
        )
        vm.addClip(clip)
        vm.selectClip(clip.id)
        vm.seek(500L)
        vm.setMovePosition(42f, -28f, 0f)

        // 1. Scale Position Lock blocks pan both on multi-touch zero-zoom frames and tiny zoom deltas
        vm.setScalePositionLocked(true)
        vm.updateClipTransform(clip.id, panX = 35f, panY = -19f, zoom = 1.0f, rot = 0f, isMultiTouch = true)
        vm.updateClipTransform(clip.id, panX = 20f, panY = 15f, zoom = 1.0005f, rot = 0f, isMultiTouch = false)
        var t = vm.currentProject.value.findClip(clip.id)!!.baseTransform
        assertEquals(42f, t.positionX, 0.01f)
        assertEquals(-28f, t.positionY, 0.01f)
        assertTrue(t.scaleX > 1.0004f)
        vm.setScalePositionLocked(false)

        // 2. Rotate Position Lock blocks pan on multi-touch pause frames and sub-degree rotation deltas
        vm.setRotatePositionLocked(true)
        vm.updateClipTransform(clip.id, panX = -60f, panY = 44f, zoom = 1.0f, rot = 0f, isMultiTouch = true)
        vm.updateClipTransform(clip.id, panX = -25f, panY = 18f, zoom = 1.0f, rot = 0.01f, isMultiTouch = false)
        t = vm.currentProject.value.findClip(clip.id)!!.baseTransform
        assertEquals(42f, t.positionX, 0.01f)
        assertEquals(-28f, t.positionY, 0.01f)
        assertEquals(0.01f, t.rotation, 0.002f)

        // 3. Z Depth Lock preserves XY position while still changing positionZ and perspective scale
        vm.setZPositionLocked(true)
        vm.adjustMoveDelta(deltaX = 55f, deltaY = -33f, deltaZ = 180f, respectZPositionLock = true)
        vm.setMovePosition(posX = 999f, posY = -888f, posZ = 220f, respectZPositionLock = true)
        t = vm.currentProject.value.findClip(clip.id)!!.baseTransform
        assertEquals(42f, t.positionX, 0.01f)
        assertEquals(-28f, t.positionY, 0.01f)
        assertEquals(220f, t.positionZ, 0.01f)
        assertTrue(com.kidgamer0022.supernova.engine.KeyframeEvaluator.perspectiveScaleForZ(t.positionZ) > 1f)
    }

    @Test
    fun testEffectDurationExtensionGrowsClipAndProject() {
        val repo = com.kidgamer0022.supernova.data.ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_duration_ext_test",
            title = "Sample Video",
            startTimeMs = 0L,
            durationMs = 3000L
        )
        vm.addClip(clip)
        vm.selectClip(clip.id)

        val fxPreset = com.kidgamer0022.supernova.data.EffectCatalog.findById("fx_copy_background")!!
        vm.addEffectPreset(fxPreset)

        val targetClip = repo.currentProject.value.findClip(clip.id)!!
        val addedFx = targetClip.effects.first()
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.COPY_BACKGROUND, addedFx.effectiveKernel)

        // Increase duration of effect past initial clip duration (3000ms -> 8500ms total window)
        vm.moveEffectWindow(effectId = addedFx.id, startOffsetMs = 1200L, durationMs = 7300L)

        val updatedClip = repo.currentProject.value.findClip(clip.id)!!
        val updatedFx = updatedClip.effects.first { it.id == addedFx.id }

        assertEquals(1200L, updatedFx.startOffsetMs)
        assertEquals(7300L, updatedFx.durationMs)
        assertEquals(8500L, updatedClip.durationMs)
        assertTrue(repo.currentProject.value.durationMs >= 8500L)
        assertTrue(updatedFx.isActiveAt(8000L))
        assertFalse(updatedFx.isActiveAt(9000L))
    }

    @Test
    fun testCopyBackgroundEffectPresetModulationAndPersistence() {
        val repo = com.kidgamer0022.supernova.data.ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val standardPreset = com.kidgamer0022.supernova.data.EffectCatalog.findById("fx_copy_background")!!
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.COPY_BACKGROUND, standardPreset.kernel)
        assertEquals(2, standardPreset.defaultCopyBgMirrorCount)
        assertEquals("Flip H", standardPreset.defaultCopyBgLayoutMode)

        val kaleidoPreset = com.kidgamer0022.supernova.data.EffectCatalog.findById("fx_copy_background_kaleido")!!
        assertEquals(6, kaleidoPreset.defaultCopyBgMirrorCount)
        assertEquals("Radial", kaleidoPreset.defaultCopyBgLayoutMode)

        // Evaluate modulation for Flip H (2 mirrors)
        val effectFlipH = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_cb_1",
            customName = "Copy Background",
            type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.COPY_BACKGROUND,
            intensity = 0.85f,
            copyBgMirrorCount = 4,
            copyBgLayoutMode = "Flip H",
            copyBgSpread = 0.60f,
            copyBgScaleStep = 0.90f,
            copyBgFlipAlternate = true
        )
        val modH = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(effectFlipH),
            clipLocalMs = 500L,
            globalTimeMs = 500L,
            canvasW = 400f,
            canvasH = 400f,
            scaleRef = 1.0f
        )
        val cbSpecH = modH.copyBackground
        assertNotNull(cbSpecH)
        assertEquals(4, cbSpecH!!.instances.size)
        // Alternate flip makes scaleX negative on odd rings
        assertTrue(cbSpecH.instances.any { it.scaleX < 0f })

        // Evaluate modulation for Radial (6 mirrors)
        val effectRadial = effectFlipH.copy(
            id = "fx_cb_2",
            copyBgMirrorCount = 6,
            copyBgLayoutMode = "Radial"
        )
        val modRad = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(effectRadial),
            clipLocalMs = 500L,
            globalTimeMs = 500L,
            canvasW = 500f,
            canvasH = 500f,
            scaleRef = 1.0f
        )
        val cbSpecRad = modRad.copyBackground
        assertNotNull(cbSpecRad)
        assertEquals(6, cbSpecRad!!.instances.size)

        // Roundtrip JSON serialization of all 8 copyBg* fields
        val testClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_copy_bg_json",
            title = "Mirrored Clip",
            startTimeMs = 0L,
            durationMs = 4000L,
            effects = listOf(
                effectFlipH.copy(
                    copyBgMirrorCount = 8,
                    copyBgLayoutMode = "Quad",
                    copyBgSpread = 0.82f,
                    copyBgScaleStep = 0.94f,
                    copyBgAngleDeg = 45f,
                    copyBgOpacityDecay = 0.72f,
                    copyBgFlipAlternate = false,
                    copyBgTintMix = 0.38f
                )
            )
        )
        vm.addClip(testClip)
        val encoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.encode(vm.currentProject.value)
        val decoded = com.kidgamer0022.supernova.data.local.ProjectJsonCodec.decode(encoded)!!
        val decodedFx = decoded.findClip("clip_copy_bg_json")!!.effects.first()
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.COPY_BACKGROUND, decodedFx.effectiveKernel)
        assertEquals(8, decodedFx.copyBgMirrorCount)
        assertEquals("Quad", decodedFx.copyBgLayoutMode)
        assertEquals(0.82f, decodedFx.copyBgSpread, 0.001f)
        assertEquals(0.94f, decodedFx.copyBgScaleStep, 0.001f)
        assertEquals(45f, decodedFx.copyBgAngleDeg, 0.001f)
        assertEquals(0.72f, decodedFx.copyBgOpacityDecay, 0.001f)
        assertFalse(decodedFx.copyBgFlipAlternate)
        assertEquals(0.38f, decodedFx.copyBgTintMix, 0.001f)
    }

    @Test
    fun testTimelineEffectMoveAndDurationAdjustment() {
        val repo = com.kidgamer0022.supernova.data.ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val fx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_timeline_drag",
            customName = "Glow Pulse",
            type = com.kidgamer0022.supernova.model.EffectType.GLOW,
            startOffsetMs = 0L,
            durationMs = 2000L
        )
        val clip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_timeline_test",
            title = "Test Clip",
            startTimeMs = 0L,
            durationMs = 4000L,
            effects = listOf(fx)
        )
        vm.addClip(clip)

        // 1. Move effect window across timeline (from 0ms offset to 1200ms offset)
        vm.moveEffectWindow("clip_timeline_test", "fx_timeline_drag", startOffsetMs = 1200L, durationMs = 2000L)
        var updatedClip = vm.currentProject.value.findClip("clip_timeline_test")!!
        var updatedFx = updatedClip.effects.first { it.id == "fx_timeline_drag" }
        assertEquals(1200L, updatedFx.startOffsetMs)
        assertEquals(2000L, updatedFx.durationMs)
        assertEquals(4000L, updatedClip.durationMs)

        // 2. Adjust effect duration directly (extend duration from 2000ms to 5000ms in timeline)
        // Since startOffset (1200ms) + duration (5000ms) = 6200ms > clip's 4000ms, the clip auto-extends!
        vm.moveEffectWindow("clip_timeline_test", "fx_timeline_drag", startOffsetMs = 1200L, durationMs = 5000L)
        updatedClip = vm.currentProject.value.findClip("clip_timeline_test")!!
        updatedFx = updatedClip.effects.first { it.id == "fx_timeline_drag" }
        assertEquals(1200L, updatedFx.startOffsetMs)
        assertEquals(5000L, updatedFx.durationMs)
        assertEquals(6200L, updatedClip.durationMs)
        assertTrue(vm.currentProject.value.durationMs >= 6200L)

        // 3. Move effect further right (e.g. to 3000ms offset with 5000ms duration -> clip reaches 8000ms)
        vm.moveEffectWindow("clip_timeline_test", "fx_timeline_drag", startOffsetMs = 3000L, durationMs = 5000L)
        updatedClip = vm.currentProject.value.findClip("clip_timeline_test")!!
        updatedFx = updatedClip.effects.first { it.id == "fx_timeline_drag" }
        assertEquals(3000L, updatedFx.startOffsetMs)
        assertEquals(5000L, updatedFx.durationMs)
        assertEquals(8000L, updatedClip.durationMs)
        assertTrue(vm.currentProject.value.durationMs >= 8000L)
    }

    @Test
    fun testClipDurationTrimAcrossAllMediaTypes() {
        val repo = com.kidgamer0022.supernova.data.ProjectRepository()
        val vm = com.kidgamer0022.supernova.ui.EditorViewModel(repository = repo)

        val photoClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_photo",
            title = "sunset.png",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            mediaUri = "file:///tmp/sunset.png",
            startTimeMs = 0L,
            durationMs = 3000L
        )
        val videoClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_video",
            title = "take1.mp4",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            mediaUri = "file:///tmp/take1.mp4",
            startTimeMs = 1000L,
            durationMs = 4000L
        )
        val gifClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_gif",
            title = "loop.gif",
            type = com.kidgamer0022.supernova.model.ClipType.VIDEO_SAMPLE,
            mediaUri = "file:///tmp/loop.gif",
            startTimeMs = 0L,
            durationMs = 2000L
        )
        val shape2dClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_2d_shape",
            title = "Circle",
            type = com.kidgamer0022.supernova.model.ClipType.SHAPE,
            startTimeMs = 500L,
            durationMs = 2500L
        )
        val text2dClip = com.kidgamer0022.supernova.model.ClipItem(
            id = "clip_2d_text",
            title = "Title",
            type = com.kidgamer0022.supernova.model.ClipType.TEXT,
            startTimeMs = 0L,
            durationMs = 3000L
        )
        listOf(photoClip, videoClip, gifClip, shape2dClip, text2dClip).forEach { vm.addClip(it) }

        // Swipe right arrow on photo -> extend to 7500ms
        vm.moveClipTimingFromOptions("clip_photo", 0L, 7500L)
        assertEquals(7500L, vm.currentProject.value.findClip("clip_photo")!!.durationMs)
        assertEquals(7500L, vm.currentProject.value.findClip("clip_photo")!!.endTimeMs)

        // Swipe left arrow on video -> shift start from 1000ms to 2000ms, keep end at 5000ms
        vm.moveClipTimingFromOptions("clip_video", 2000L, 3000L)
        assertEquals(2000L, vm.currentProject.value.findClip("clip_video")!!.startTimeMs)
        assertEquals(3000L, vm.currentProject.value.findClip("clip_video")!!.durationMs)
        assertEquals(5000L, vm.currentProject.value.findClip("clip_video")!!.endTimeMs)

        // Swipe right arrow on GIF -> extend past initial project duration
        vm.moveClipTimingFromOptions("clip_gif", 0L, 9500L)
        assertEquals(9500L, vm.currentProject.value.findClip("clip_gif")!!.durationMs)
        assertTrue(vm.currentProject.value.durationMs >= 9500L)

        // Adjust normal 2D shape and text duration
        vm.moveClipTimingFromOptions("clip_2d_shape", 1000L, 6000L)
        assertEquals(1000L, vm.currentProject.value.findClip("clip_2d_shape")!!.startTimeMs)
        assertEquals(6000L, vm.currentProject.value.findClip("clip_2d_shape")!!.durationMs)

        vm.moveClipTimingFromOptions("clip_2d_text", 0L, 1200L)
        assertEquals(1200L, vm.currentProject.value.findClip("clip_2d_text")!!.durationMs)
    }

    @Test
    fun testEnhancedOpticalEffectModulation() {
        val baseTimeMs = 1200L
        val halationFx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_opt_halation",
            type = com.kidgamer0022.supernova.model.EffectType.GLOW,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.HALATION_RING,
            intensity = 0.85f,
            colorHex = 0xFFFF5533L,
            paramA = 0.7f,
            paramB = 0.6f,
            isEnabled = true
        )
        val halationMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(halationFx),
            clipLocalMs = baseTimeMs,
            globalTimeMs = baseTimeMs,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(halationMod.bloomIntensity > 0.5f)
        assertTrue(halationMod.bloomTintMix > 0.5f)
        assertEquals(0xFFFF5533L, halationMod.bloomColorHex)
        assertNotNull(halationMod.combinedColorMatrix)

        val flareFx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_opt_flare",
            type = com.kidgamer0022.supernova.model.EffectType.GLOW,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.ANAMORPHIC_FLARE,
            intensity = 0.9f,
            colorHex = 0xFF00E5FFL,
            secondaryColorHex = 0xFFFF9E44L,
            paramA = 0.8f,
            paramB = 0.5f,
            isEnabled = true
        )
        val flareMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(flareFx),
            clipLocalMs = baseTimeMs,
            globalTimeMs = baseTimeMs,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(flareMod.bloomIntensity > 0.4f)
        assertTrue(flareMod.rgbSplitPx > 0f)
        assertTrue(flareMod.rgbSplitTriChannel)

        val neonFx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_opt_neon",
            type = com.kidgamer0022.supernova.model.EffectType.GLOW,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.NEON_EDGES,
            intensity = 0.8f,
            colorHex = 0xFFFF00A8L,
            paramA = 0.6f,
            isEnabled = true
        )
        val neonMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(neonFx),
            clipLocalMs = baseTimeMs,
            globalTimeMs = baseTimeMs,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(neonMod.bloomIntensity > 0.4f)
        assertEquals(0xFFFF00A8L, neonMod.bloomColorHex)
        assertTrue(neonMod.bloomTintMix >= 0.6f)
        assertNotNull(neonMod.combinedColorMatrix)

        val leakFx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_opt_leak",
            type = com.kidgamer0022.supernova.model.EffectType.GLOW,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.LIGHT_LEAK,
            intensity = 0.75f,
            colorHex = 0xFFFF8822L,
            paramA = 0.65f,
            isEnabled = true
        )
        val leakMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(leakFx),
            clipLocalMs = baseTimeMs,
            globalTimeMs = baseTimeMs,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(leakMod.bloomIntensity > 0.2f)
        assertNotNull(leakMod.combinedColorMatrix)

        val speedLinesFx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_opt_speed",
            type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.SPEED_LINES,
            intensity = 0.9f,
            paramA = 0.8f,
            isEnabled = true
        )
        val speedMod = com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
            effects = listOf(speedLinesFx),
            clipLocalMs = baseTimeMs,
            globalTimeMs = baseTimeMs,
            canvasW = 1080f,
            canvasH = 1920f,
            scaleRef = 1.0f
        )
        assertTrue(speedMod.radialBlurZoomStrength > 0.02f)

        val tintedBloom = com.kidgamer0022.supernova.engine.EffectCompositor.createTintedBloomMatrix(
            baseCm = null,
            tintHex = 0xFF00E5FFL,
            tintMix = 0.65f
        )
        assertNotNull(tintedBloom)
        assertEquals(20, tintedBloom!!.size)
        assertTrue(tintedBloom[14] > tintedBloom[4]) // Cyan blue offset > red offset

        val warmLift = com.kidgamer0022.supernova.engine.EffectCompositor.createWarmHighlightLiftMatrix(
            tintHex = 0xFFFF4400L,
            strength = 0.35f
        )
        assertEquals(20, warmLift.size)
        assertTrue(warmLift[0] > 1.0f && warmLift[4] > warmLift[14]) // Red gain & offset lifted
    }

    @Test
    fun testMirrorKaleidoscopeTiltShiftAndOpticalCoupling() {
        val eval = { fx: com.kidgamer0022.supernova.model.VideoEffect, t: Long ->
            com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
                effects = listOf(fx),
                clipLocalMs = t,
                globalTimeMs = t,
                canvasW = 1080f,
                canvasH = 1920f,
                scaleRef = 1.0f
            )
        }

        // MIRROR_SPLIT: horizontal, vertical, and quad
        val mirrorH = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_mirror_h",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.MIRROR_SPLIT,
                intensity = 0.9f,
                paramA = 0.4f,
                variantEnabled = false,
                isEnabled = true
            ),
            500L
        )
        assertNotNull(mirrorH.mirrorSpec)
        assertFalse(mirrorH.mirrorSpec!!.isKaleidoscope)
        assertFalse(mirrorH.mirrorSpec!!.vertical)
        assertFalse(mirrorH.mirrorSpec!!.quadSplit)
        assertEquals(2, mirrorH.mirrorSpec!!.folds)

        val mirrorV = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_mirror_v",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.MIRROR_SPLIT,
                intensity = 0.9f,
                paramA = 0.4f,
                variantEnabled = true,
                isEnabled = true
            ),
            500L
        )
        assertNotNull(mirrorV.mirrorSpec)
        assertTrue(mirrorV.mirrorSpec!!.vertical)
        assertFalse(mirrorV.mirrorSpec!!.quadSplit)

        val mirrorQuad = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_mirror_q",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.MIRROR_SPLIT,
                intensity = 0.9f,
                paramA = 0.85f,
                isEnabled = true
            ),
            500L
        )
        assertNotNull(mirrorQuad.mirrorSpec)
        assertTrue(mirrorQuad.mirrorSpec!!.quadSplit)
        assertEquals(4, mirrorQuad.mirrorSpec!!.folds)

        // KALEIDOSCOPE: folds 4..10 and advancing rotationDeg
        val kaleidoFx = com.kidgamer0022.supernova.model.VideoEffect(
            id = "fx_kaleido",
            type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
            kernel = com.kidgamer0022.supernova.model.EffectKernel.KALEIDOSCOPE,
            intensity = 0.85f,
            paramA = 0.65f,
            speed = 1.2f,
            isEnabled = true
        )
        val k1 = eval(kaleidoFx, 400L)
        val k2 = eval(kaleidoFx, 1400L)
        assertNotNull(k1.mirrorSpec)
        assertTrue(k1.mirrorSpec!!.isKaleidoscope)
        assertTrue(k1.mirrorSpec!!.folds in 4..10)
        assertTrue(kotlin.math.abs(k2.mirrorSpec!!.rotationDeg - k1.mirrorSpec!!.rotationDeg) > 1f)

        // TILT_SHIFT: center tracks paramB and halfBand narrows as paramA rises
        val tiltWide = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_tilt_w",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.TILT_SHIFT,
                intensity = 0.8f,
                paramA = 0.2f,
                paramB = 0.25f,
                isEnabled = true
            ),
            500L
        )
        val tiltNarrow = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_tilt_n",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.TILT_SHIFT,
                intensity = 0.8f,
                paramA = 0.9f,
                paramB = 0.85f,
                isEnabled = true
            ),
            500L
        )
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.TILT_SHIFT, tiltWide.blurKernelMode)
        assertTrue(tiltNarrow.tiltShiftCenterFrac > tiltWide.tiltShiftCenterFrac)
        assertTrue(tiltNarrow.tiltShiftHalfBandFrac < tiltWide.tiltShiftHalfBandFrac)

        // FROSTED_GLASS sheen
        val frostMod = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_frost",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.FROSTED_GLASS,
                intensity = 0.85f,
                paramA = 0.6f,
                paramC = 0.7f,
                isEnabled = true
            ),
            500L
        )
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.FROSTED_GLASS, frostMod.blurKernelMode)
        assertTrue(frostMod.frostedGlassSheen > 0.2f)

        // STARBURST and LIGHT_SWEEP bloom coupling
        val starMod = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_star",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.STARBURST,
                intensity = 0.85f,
                colorHex = 0xFFFFE57FL,
                paramC = 0.65f,
                isEnabled = true
            ),
            500L
        )
        assertTrue(starMod.bloomIntensity > 0.4f)
        assertEquals(0xFFFFE57FL, starMod.bloomColorHex)

        val sweepMod = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_sweep",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.LIGHT_SWEEP,
                intensity = 0.9f,
                colorHex = 0xFF00E5FFL,
                paramB = 0f,
                speed = 1.0f,
                isEnabled = true
            ),
            1600L // sweepProgress = (1.6*0.45)%1.45 - 0.22 = 0.50 (dead center)
        )
        assertTrue(sweepMod.bloomIntensity > 0.35f)
        assertEquals(0xFF00E5FFL, sweepMod.bloomColorHex)

        // OLD_FILM_SCRATCH, FILM_GRAIN, CRT_CURVATURE, and COLOR_PULSE
        val oldFilmMod = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_oldfilm",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.OLD_FILM_SCRATCH,
                intensity = 0.8f,
                paramA = 0.6f,
                isEnabled = true
            ),
            700L
        )
        assertNotNull(oldFilmMod.combinedColorMatrix)

        val grainMod = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_grain",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.FILM_GRAIN,
                intensity = 0.8f,
                isEnabled = true
            ),
            700L
        )
        assertNotNull(grainMod.combinedColorMatrix)

        val crtMod = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_crt",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.CRT_CURVATURE,
                intensity = 0.85f,
                paramA = 0.7f,
                isEnabled = true
            ),
            700L
        )
        assertTrue(crtMod.scaleXMult > 1.03f)
        assertTrue(crtMod.scaleYMult > 1.03f)
        assertNotNull(crtMod.combinedColorMatrix)

        val colorPulseMod = eval(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_pulse",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.COLOR_PULSE,
                intensity = 0.9f,
                colorHex = 0xFFFF00A8L,
                isEnabled = true
            ),
            650L
        )
        assertTrue(colorPulseMod.bloomIntensity > 0.1f)
        assertNotNull(colorPulseMod.combinedColorMatrix)
    }

    @Test
    fun testTruePixelMeshWarpPixelateAndEdgeGlowModulation() {
        fun evalFx(fx: com.kidgamer0022.supernova.model.VideoEffect, tMs: Long = 500L) =
            com.kidgamer0022.supernova.engine.EffectCompositor.evaluateClipModulation(
                effects = listOf(fx),
                clipLocalMs = tMs,
                globalTimeMs = tMs,
                canvasW = 1080f,
                canvasH = 1920f,
                scaleRef = 1.0f
            )

        // 1. PIXELATE scales inversely with paramA and directly with intensity
        val coarsePix = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_pix_coarse",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.PIXELATE,
                intensity = 0.9f,
                paramA = 0.2f,
                isEnabled = true
            )
        )
        val finePix = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_pix_fine",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.PIXELATE,
                intensity = 0.9f,
                paramA = 0.85f,
                isEnabled = true
            )
        )
        val lowIntPix = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_pix_low",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.PIXELATE,
                intensity = 0.25f,
                paramA = 0.2f,
                isEnabled = true
            )
        )
        assertTrue(coarsePix.pixelateBlockPx > 4f)
        assertTrue(coarsePix.pixelateBlockPx > finePix.pixelateBlockPx)
        assertTrue(coarsePix.pixelateBlockPx > lowIntPix.pixelateBlockPx)

        // 2. WAVE_WARP, WATER_RIPPLE, LENS_DISTORTION (barrel vs pincushion), CRT_CURVATURE, and VORTEX_SWIRL
        val waveMod = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_wave",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.WAVE_WARP,
                intensity = 0.85f,
                paramA = 0.6f,
                paramC = 0.7f,
                variantEnabled = true,
                isEnabled = true
            )
        )
        assertNotNull(waveMod.meshWarp)
        assertTrue(waveMod.meshWarp!!.isActive)
        assertTrue(waveMod.meshWarp!!.verticalWave)
        assertTrue(waveMod.meshWarp!!.waveAmpFrac > 0.005f)

        val rippleMod = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_ripple",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.WATER_RIPPLE,
                intensity = 0.85f,
                paramA = 0.55f,
                paramC = 0.6f,
                isEnabled = true
            )
        )
        assertNotNull(rippleMod.meshWarp)
        assertTrue(rippleMod.meshWarp!!.isActive)
        assertTrue(rippleMod.meshWarp!!.rippleAmpFrac > 0.005f)

        val barrelMod = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_lens_b",
                type = com.kidgamer0022.supernova.model.EffectType.LENS_DISTORTION,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.LENS_DISTORTION,
                intensity = 0.9f,
                paramA = 0.7f,
                variantEnabled = false,
                isEnabled = true
            )
        )
        val pincushionMod = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_lens_p",
                type = com.kidgamer0022.supernova.model.EffectType.LENS_DISTORTION,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.LENS_DISTORTION,
                intensity = 0.9f,
                paramA = 0.7f,
                variantEnabled = true,
                isEnabled = true
            )
        )
        assertNotNull(barrelMod.meshWarp)
        assertNotNull(pincushionMod.meshWarp)
        assertTrue(barrelMod.meshWarp!!.lensStrength > 0f)
        assertTrue(pincushionMod.meshWarp!!.lensStrength < 0f)

        val crtMesh = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_crt_mesh",
                type = com.kidgamer0022.supernova.model.EffectType.LENS_DISTORTION,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.CRT_CURVATURE,
                intensity = 0.85f,
                paramA = 0.65f,
                isEnabled = true
            )
        )
        assertNotNull(crtMesh.meshWarp)
        assertTrue(crtMesh.meshWarp!!.lensStrength > 0f)

        val swirlCw = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_swirl_cw",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.VORTEX_SWIRL,
                intensity = 0.85f,
                paramA = 0.65f,
                variantEnabled = false,
                isEnabled = true
            )
        )
        val swirlCcw = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_swirl_ccw",
                type = com.kidgamer0022.supernova.model.EffectType.WAVE_WARP,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.VORTEX_SWIRL,
                intensity = 0.85f,
                paramA = 0.65f,
                variantEnabled = true,
                isEnabled = true
            )
        )
        assertNotNull(swirlCw.meshWarp)
        assertNotNull(swirlCcw.meshWarp)
        assertTrue(swirlCw.meshWarp!!.vortexTwistDeg > 5f)
        assertTrue(swirlCcw.meshWarp!!.vortexTwistDeg < -5f)

        // 3. NEON_EDGES and SKETCH_CONTOUR EdgeGlowSpec population
        val neonMod = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_neon",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.NEON_EDGES,
                intensity = 0.88f,
                colorHex = 0xFF00F0FFL,
                secondaryColorHex = 0xFFFF00A8L,
                isEnabled = true
            )
        )
        assertNotNull(neonMod.edgeGlow)
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.NEON_EDGES, neonMod.edgeGlow!!.mode)
        assertEquals(0xFF00F0FFL, neonMod.edgeGlow!!.colorHex)
        assertEquals(0xFFFF00A8L, neonMod.edgeGlow!!.secondaryColorHex)

        val sketchMod = evalFx(
            com.kidgamer0022.supernova.model.VideoEffect(
                id = "fx_sketch",
                type = com.kidgamer0022.supernova.model.EffectType.GLOW,
                kernel = com.kidgamer0022.supernova.model.EffectKernel.SKETCH_CONTOUR,
                intensity = 0.88f,
                colorHex = 0xFF1F2430L,
                isEnabled = true
            )
        )
        assertNotNull(sketchMod.edgeGlow)
        assertEquals(com.kidgamer0022.supernova.model.EffectKernel.SKETCH_CONTOUR, sketchMod.edgeGlow!!.mode)
        assertEquals(0xFF1F2430L, sketchMod.edgeGlow!!.colorHex)

        // 4. PixelEffectEngine.buildMeshVertices displaces interior vertices relative to identity grid
        val identityVerts = com.kidgamer0022.supernova.engine.PixelEffectEngine.buildMeshVertices(
            destLeft = 0f,
            destTop = 0f,
            destRight = 200f,
            destBottom = 200f,
            meshSpec = com.kidgamer0022.supernova.engine.MeshWarpSpec()
        )
        val warpedVerts = com.kidgamer0022.supernova.engine.PixelEffectEngine.buildMeshVertices(
            destLeft = 0f,
            destTop = 0f,
            destRight = 200f,
            destBottom = 200f,
            meshSpec = waveMod.meshWarp!!
        )
        val midVertexIdx = ((com.kidgamer0022.supernova.engine.PixelEffectEngine.MESH_ROWS / 2) *
            (com.kidgamer0022.supernova.engine.PixelEffectEngine.MESH_COLS + 1) +
            (com.kidgamer0022.supernova.engine.PixelEffectEngine.MESH_COLS / 2)) * 2
        val maxDelta = (0 until identityVerts.size step 2).maxOf { i ->
            kotlin.math.hypot(warpedVerts[i] - identityVerts[i], warpedVerts[i + 1] - identityVerts[i + 1])
        }
        assertTrue("Expected noticeable mesh deformation, got $maxDelta", maxDelta > 1.5f)
        assertTrue(identityVerts[midVertexIdx] == 100f && identityVerts[midVertexIdx + 1] == 100f)

        // 5. Smoke-test Sobel edge bitmap extraction & draw methods on a Robolectric Bitmap + Canvas
        val srcBmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        val srcCanvas = android.graphics.Canvas(srcBmp)
        srcCanvas.drawColor(android.graphics.Color.BLACK)
        val boxPaint = android.graphics.Paint().apply { color = android.graphics.Color.WHITE }
        srcCanvas.drawRect(16f, 16f, 48f, 48f, boxPaint)

        val edgeBmp = com.kidgamer0022.supernova.engine.PixelEffectEngine.getOrBuildEdgeBitmap(srcBmp, neonMod.edgeGlow!!)
        assertNotNull(edgeBmp)
        var nonTransparentCount = 0
        val outPixels = IntArray(edgeBmp!!.width * edgeBmp.height)
        edgeBmp.getPixels(outPixels, 0, edgeBmp.width, 0, 0, edgeBmp.width, edgeBmp.height)
        for (px in outPixels) {
            if (android.graphics.Color.alpha(px) > 10) nonTransparentCount++
        }
        assertTrue("Expected Sobel detector to light up white box boundary", nonTransparentCount > 20)

        val dstBmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        val dstCanvas = android.graphics.Canvas(dstBmp)
        val rect = android.graphics.RectF(0f, 0f, 64f, 64f)
        com.kidgamer0022.supernova.engine.PixelEffectEngine.drawProcessedBitmap(
            canvas = dstCanvas,
            bitmap = srcBmp,
            destRect = rect,
            alpha = 1f,
            colorFilter = null,
            modulation = coarsePix,
            blurRadiusOverridePx = 0f
        )
        com.kidgamer0022.supernova.engine.PixelEffectEngine.drawPyramidBlurPass(
            canvas = dstCanvas,
            bitmap = srcBmp,
            destRect = rect,
            radiusPx = 8f,
            alpha = 0.6f,
            colorFilter = null,
            blendModeScreen = true,
            meshSpec = waveMod.meshWarp
        )
        com.kidgamer0022.supernova.engine.PixelEffectEngine.drawEdgeDetectPass(
            canvas = dstCanvas,
            bitmap = srcBmp,
            destRect = rect,
            edgeSpec = neonMod.edgeGlow!!,
            baseAlpha = 1f,
            meshSpec = waveMod.meshWarp
        )

        srcBmp.recycle()
        dstBmp.recycle()
    }
}


