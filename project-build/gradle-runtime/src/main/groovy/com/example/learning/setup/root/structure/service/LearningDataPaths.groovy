package com.example.learning.setup.root.structure.service

/**
 * Build-only Java learning data shared by every Portal projection.
 * The consumer repository publishes/deploys these files separately.
 */
final class LearningDataPaths {

    static final String ROOT_DIRECTORY = 'build/learning-data/java'
    static final String MODULE_DIRECTORY = "${ROOT_DIRECTORY}/module"
    static final String CATALOG_FILE = "${ROOT_DIRECTORY}/module-catalog.json"

    /** Locate authored source modules; keep fixture and legacy layout compatible. */
    static File sourceModuleRoot(File repositoryRoot) {
        File current = new File(repositoryRoot, 'learning-platform-data/module')
        return current.isDirectory() ? current.canonicalFile :
                new File(repositoryRoot, 'module').canonicalFile
    }

    /** Locate authoring instructions and transient worker state. */
    static File sourceAgentRoot(File repositoryRoot) {
        File current = new File(repositoryRoot, 'learning-platform-data/module-generate-agent')
        return current.isDirectory() ? current.canonicalFile :
                new File(repositoryRoot, 'module-generate-agent').canonicalFile
    }

    /** Translate the stable I3 `module/...` location into the physical source. */
    static File sourceModulePath(File repositoryRoot, String location) {
        if (location?.startsWith('module/')) {
            return new File(sourceModuleRoot(repositoryRoot),
                    location.substring('module/'.length())).canonicalFile
        }
        return new File(repositoryRoot, location).canonicalFile
    }

    private LearningDataPaths() {
    }
}
