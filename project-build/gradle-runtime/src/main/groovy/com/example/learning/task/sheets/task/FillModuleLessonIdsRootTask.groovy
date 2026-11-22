package com.example.learning.task.sheets.task

import com.example.learning.setup.root.structure.service.LearningDataPaths

import com.example.learning.task.sheets.service.MenuLessonIdFillService
import com.example.learning.task.sheets.service.RoadmapSheetImportService
import com.example.learning.task.sheets.service.SheetsMetadataReaderService
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction

/**
 * STEP 3 Prime-only root entrypoint for the existing MenuLessonIdFillService.
 * It is registered regardless of module USE_TASK. No new ID generator exists.
 */
abstract class FillModuleLessonIdsRootTask extends DefaultTask {
    @Input
    @Optional
    abstract Property<String> getFileUrl()

    @Input
    @Optional
    abstract Property<String> getSheetId()

    @Input
    abstract Property<String> getMode()

    @TaskAction
    void fillIds() {
        if (!fileUrl.orNull?.trim() || !sheetId.orNull?.trim()) {
            throw new GradleException(
                    'STEP 3 requires -PfileUrl=<Google Sheets URL> -PsheetID=<tab gid>.')
        }
        String value = mode.get().trim().toUpperCase(Locale.ROOT)
        if (!(value in ['DRY_RUN', 'APPLY'])) {
            throw new GradleException('STEP 3 ID task requires -PsheetMode=DRY_RUN or APPLY.')
        }
        if (project != project.rootProject) {
            throw new GradleException('STEP 3 ID task must run at Gradle root.')
        }

        SheetsMetadataReaderService reader = new SheetsMetadataReaderService()
        boolean apply = value == 'APPLY'
        Map<String, Object> context = apply
                ? reader.openTabForWrite(fileUrl.get(), sheetId.get())
                : reader.openTab(fileUrl.get(), sheetId.get())
        // The I3 path is the canonical module location; do not trust a
        // caller-supplied module name. This mirrors the existing importer.
        File root = project.rootProject.projectDir.canonicalFile
        String location = context.moduleLocation as String
        RoadmapSheetImportService.resolveDestination(root, location)
        File module = LearningDataPaths.sourceModulePath(root, location).canonicalFile
        if (!module.isDirectory() || !module.toPath().startsWith(
                LearningDataPaths.sourceModuleRoot(root).canonicalFile.toPath())) {
            throw new GradleException('STEP 3 I3 does not identify an existing module: ' + location)
        }
        Map<String, Object> result = new MenuLessonIdFillService().execute(context, apply)
        logger.lifecycle(
                '[STEP3-LESSON-IDS] mode={}, status={}, tab={}, gid={}, module={}, chapters={}, lessons={}, changed={}',
                value, result.status, result.tab, result.gid,
                location, result.chapters, result.lessons, result.changed)
    }
}
