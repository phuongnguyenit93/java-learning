package com.example.learning.task.sheets.task

import com.example.learning.setup.root.structure.service.LearningDataPaths

import com.example.learning.task.sheets.service.Step5GroupFileService
import com.example.learning.task.sheets.service.SheetsMetadataReaderService
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction

/** STEP 5 PREPARE or Knowledge C:N / Difficult O / Summary AC PUBLISH (code only). */
abstract class Step5GroupTask extends DefaultTask {
    @Input abstract Property<String> getOperation()
    @Input @Optional abstract Property<String> getFileUrl()
    @Input @Optional abstract Property<String> getSheetId()
    @Input @Optional abstract Property<String> getSheetName()
    @Input abstract Property<String> getMode()

    @TaskAction
    void runStep5() {
        if (!fileUrl.orNull?.trim() || !sheetId.orNull?.trim() ||
                !sheetName.orNull?.trim()) {
            throw new GradleException(
                    'STEP 5 requires -PfileUrl=<url> -PsheetID=<gid> -PsheetName=<actual tab title>.')
        }
        String selectedMode = mode.get().trim().toUpperCase(Locale.ROOT)
        if (!(selectedMode in ['DRY_RUN', 'APPLY'])) {
            throw new GradleException('Use -PsheetMode=DRY_RUN or APPLY.')
        }
        if (operation.get() == 'PREPARE' && selectedMode != 'APPLY') {
            throw new GradleException('STEP 5 PREPARE creates local files: select APPLY.')
        }
        File root = project.rootProject.projectDir.canonicalFile
        File module = project.projectDir.canonicalFile
        if (project == project.rootProject) {
            // Root entrypoint works even when I3's module has USE_TASK=FALSE.
            // Never trust a caller-selected filesystem path: derive it from
            // the verified tab I3 and check the resolved location.
            String location = new SheetsMetadataReaderService()
                    .openTab(fileUrl.get(), sheetId.get()).moduleLocation as String
            if (!location?.startsWith('module/') ||
                    location.contains('..') || location.contains('\\') ||
                    location.contains(':') || location.startsWith('/')) {
                throw new GradleException('STEP 5 I3 is not a safe module location.')
            }
            File moduleRoot = LearningDataPaths.sourceModuleRoot(root).canonicalFile
            module = LearningDataPaths.sourceModulePath(root, location).canonicalFile
            if (!module.isDirectory() ||
                    !module.toPath().startsWith(moduleRoot.toPath())) {
                throw new GradleException('STEP 5 I3 module directory was not found.')
            }
        }
        Map result = new Step5GroupFileService().execute(
                root, module,
                fileUrl.get(), sheetId.get(), sheetName.get(),
                operation.get(), selectedMode == 'APPLY')
        logger.lifecycle('[STEP5-{}] {}', operation.get(), result)
    }
}
