package com.example.learning.task.sheets.task

import com.example.learning.setup.root.structure.service.LearningDataPaths

import com.example.learning.task.sheets.service.Step4KnowledgeFileService
import com.example.learning.task.sheets.service.SheetsMetadataReaderService
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction

/** Prime-only, deterministic STEP 4 file-first preparation (no publication). */
abstract class Step4KnowledgeTask extends DefaultTask {
    @Input
    abstract Property<String> getOperation()

    @Input
    abstract Property<String> getModulePath()

    @Input
    @Optional
    abstract Property<String> getFileUrl()

    @Input
    @Optional
    abstract Property<String> getSheetId()

    /** Obtained by Prime from Google Sheets plugin, NEVER inferred as a folder name. */
    @Input
    @Optional
    abstract Property<String> getSheetName()

    @Input
    abstract Property<String> getMode()

    @TaskAction
    void executeStep4() {
        if (!fileUrl.orNull?.trim() || !sheetId.orNull?.trim() ||
                !sheetName.orNull?.trim()) {
            throw new GradleException('STEP 4 requires -PfileUrl=<url> ' +
                    '-PsheetID=<gid> -PsheetName=<actual Google tab title>.')
        }
        String operationValue = operation.get()
        if (operationValue != 'PREPARE') {
            throw new GradleException('STEP 4 only PREPAREs local files; publish C:N in STEP 5.')
        }
        String selectedMode = mode.get().trim().toUpperCase(Locale.ROOT)
        if (!(selectedMode in ['DRY_RUN', 'APPLY'])) {
            throw new GradleException('Use -PsheetMode=DRY_RUN or APPLY.')
        }
        if (operationValue == 'PREPARE' && selectedMode != 'APPLY') {
            throw new GradleException(
                    'PREPARE writes local files: explicitly pass -PsheetMode=APPLY.')
        }
        File root = project.rootProject.projectDir.canonicalFile
        File module = project.projectDir.canonicalFile
        if (project == project.rootProject) {
            // Allow STEP 4 preparation for modules with USE_TASK=FALSE, as
            // the root STEP 3 and STEP 5 entrypoints already do.
            String location = new SheetsMetadataReaderService()
                    .openTab(fileUrl.get(), sheetId.get()).moduleLocation as String
            if (!location?.startsWith('module/') ||
                    location.contains('..') || location.contains('\\') ||
                    location.contains(':') || location.startsWith('/')) {
                throw new GradleException('STEP 4 I3 is not a safe module location.')
            }
            File moduleRoot = LearningDataPaths.sourceModuleRoot(root).canonicalFile
            module = LearningDataPaths.sourceModulePath(root, location).canonicalFile
            if (!module.isDirectory() ||
                    !module.toPath().startsWith(moduleRoot.toPath())) {
                throw new GradleException('STEP 4 I3 module directory was not found.')
            }
        }
        Map result = new Step4KnowledgeFileService().execute(
                root, module,
                fileUrl.get(), sheetId.get(), sheetName.get(),
                operationValue, selectedMode == 'APPLY')
        logger.lifecycle('[STEP4-{}] {}', operationValue, result)
    }
}
