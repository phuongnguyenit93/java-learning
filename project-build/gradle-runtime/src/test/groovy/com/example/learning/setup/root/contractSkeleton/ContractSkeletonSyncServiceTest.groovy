package com.example.learning.setup.root.contractSkeleton

import com.example.learning.setup.root.contractSkeleton.service.ContractSkeletonSyncService
import groovy.json.JsonOutput
import org.gradle.api.GradleException
import org.gradle.api.logging.Logging
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.yaml.snakeyaml.Yaml

import static org.junit.Assert.*

class ContractSkeletonSyncServiceTest {
    @Rule
    public TemporaryFolder temp = new TemporaryFolder()

    @Test
    void readsBundledSchemasWithoutAnyExternalContractCheckout() {
        File root = temp.newFolder('standalone')
        def service = new ContractSkeletonSyncService(Logging.getLogger(getClass()))
        assertFalse(new File(root, 'learning-contract').exists())
        assertEquals([total: 5, updated: 5], service.sync(root))
        assertEquals([total: 5, updated: 0], service.sync(root))
        assertTrue(new File(root, 'project-build/skeleton/quiz/quiz.yml').isFile())
    }

    @Test
    void syncsOnlyAuthoringSchemasWithoutModuleOrTaskAndIsIdempotent() {
        File root = temp.newFolder('repository')
        prepareContract(root)
        def service = new ContractSkeletonSyncService(Logging.getLogger(getClass()))
        assertEquals([total: 5, updated: 5], service.sync(root, fixtureSchemas(root)))

        for (String kind in ['quiz', 'interview', 'roadmap']) {
            String filename = kind == 'roadmap' ? 'roadmap.yml' : "${kind}.yml"
            File output = new File(root, "project-build/skeleton/${kind}/${filename}")
            assertTrue(output.isFile())
            assertTrue(output.getText('UTF-8').startsWith(
                    ContractSkeletonSyncService.GENERATED_HEADER))
            assertTrue(output.getText('UTF-8').contains('# language: en'))
            Map parsed = new Yaml().load(output.getText('UTF-8')) as Map
            assertEquals([(kind == 'roadmap' ? 'roadmap' : 'questions'): []], parsed)
            assertTrue(output.getText('UTF-8').contains('authoring'))
            assertFalse(new File(root, "project-build/skeleton/${kind}/en").exists())
            assertFalse(new File(root, "project-build/skeleton/${kind}/vi").exists())
            assertFalse(new File(root, "project-build/skeleton/${kind}/question.yml").exists())
        }
        for (String language in ['vi', 'en']) {
            File reference = new File(root,
                    "project-build/skeleton/reference/${language}/references.yml")
            assertTrue(reference.isFile())
            assertTrue(reference.getText('UTF-8').contains("# language: ${language}"))
            assertTrue(reference.getText('UTF-8').contains(
                    "content/reference/${language}/references.yml"))
            assertEquals([references: []], new Yaml().load(reference.getText('UTF-8')))
        }
        assertFalse(new File(root, 'project-build/skeleton/reference/references.yml').exists())
        assertFalse(new File(root, 'project-build/skeleton/video-script').exists())
        assertFalse(new File(root, 'module').exists())
        long previous = new File(
                root, 'project-build/skeleton/roadmap/roadmap.yml'
        ).lastModified()
        assertEquals([total: 5, updated: 0], service.sync(root, fixtureSchemas(root)))
        assertEquals(previous, new File(
                root, 'project-build/skeleton/roadmap/roadmap.yml'
        ).lastModified())
    }

    @Test
    void updatesOnlyChangedSchemaAndRefusesOverwritingHumanOwnedFile() {
        File root = temp.newFolder('changes')
        prepareContract(root)
        def service = new ContractSkeletonSyncService(Logging.getLogger(getClass()))
        service.sync(root, fixtureSchemas(root))
        File contractQuiz = new File(fixtureSchemas(root), 'quiz.schema.json')
        Map schema = new groovy.json.JsonSlurper().parse(contractQuiz) as Map
        schema['x-description']['en'] = 'Updated authoring description'
        contractQuiz.setText(JsonOutput.prettyPrint(JsonOutput.toJson(schema)), 'UTF-8')
        assertEquals([total: 5, updated: 1], service.sync(root, fixtureSchemas(root)))
        assertTrue(new File(
                root, 'project-build/skeleton/quiz/quiz.yml'
        ).getText('UTF-8').contains('Updated authoring description'))

        File human = new File(root, 'project-build/skeleton/quiz/quiz.yml')
        human.setText('questions: []\n# authored manually\n', 'UTF-8')
        try {
            service.sync(root, fixtureSchemas(root))
            fail('Expected overwrite protection')
        } catch (GradleException expected) {
            assertTrue(expected.message.contains('Refusing to overwrite'))
        }
        assertTrue(human.getText('UTF-8').contains('authored manually'))
    }

    @Test
    void migratesPreviousBilingualGeneratedFilesAndProtectsManualLegacyFiles() {
        File root = temp.newFolder('legacy')
        prepareContract(root)
        def service = new ContractSkeletonSyncService(Logging.getLogger(getClass()))
        File oldEnglish = new File(root, 'project-build/skeleton/quiz/en/question.yml')
        File oldVietnamese = new File(root, 'project-build/skeleton/quiz/vi/question.yml')
        assertTrue(oldEnglish.parentFile.mkdirs())
        assertTrue(oldVietnamese.parentFile.mkdirs())
        oldEnglish.setText(ContractSkeletonSyncService.GENERATED_HEADER +
                '\n# language: en\nquestions: []\n', 'UTF-8')
        oldVietnamese.setText('questions: []\n# manually maintained\n', 'UTF-8')
        try {
            service.sync(root, fixtureSchemas(root))
            fail('Expected protection of old manually maintained content')
        } catch (GradleException expected) {
            assertTrue(expected.message.contains('Refusing to remove non-generated'))
        }
        assertFalse(new File(root, 'project-build/skeleton/quiz/quiz.yml').exists())
        assertTrue(oldVietnamese.exists())

        oldVietnamese.setText(ContractSkeletonSyncService.GENERATED_HEADER +
                '\n# language: vi\nquestions: []\n', 'UTF-8')
        assertEquals([total: 5, updated: 5], service.sync(root, fixtureSchemas(root)))
        assertFalse(oldEnglish.exists())
        assertFalse(oldVietnamese.exists())
        assertFalse(oldEnglish.parentFile.exists())
        assertFalse(oldVietnamese.parentFile.exists())
        assertTrue(new File(root, 'project-build/skeleton/quiz/quiz.yml').isFile())
        assertEquals([total: 5, updated: 0], service.sync(root, fixtureSchemas(root)))
    }

    @Test
    void renamesGeneratedQuestionSkeletonsWithoutRemovingHumanOwnedFiles() {
        File root = temp.newFolder('old-question-names')
        prepareContract(root)
        def service = new ContractSkeletonSyncService(Logging.getLogger(getClass()))
        File oldQuiz = new File(root, 'project-build/skeleton/quiz/question.yml')
        File oldInterview = new File(root, 'project-build/skeleton/interview/question.yml')
        assertTrue(oldQuiz.parentFile.mkdirs())
        assertTrue(oldInterview.parentFile.mkdirs())
        oldQuiz.setText(ContractSkeletonSyncService.GENERATED_HEADER +
                '\nquestions: []\n', 'UTF-8')
        oldInterview.setText('questions: []\n# human owned\n', 'UTF-8')
        try {
            service.sync(root, fixtureSchemas(root))
            fail('Expected legacy manual-file protection')
        } catch (GradleException expected) {
            assertTrue(expected.message.contains('Refusing to remove non-generated'))
        }
        assertFalse(new File(root, 'project-build/skeleton/quiz/quiz.yml').exists())
        assertTrue(oldQuiz.isFile())
        assertTrue(oldInterview.isFile())

        oldInterview.setText(ContractSkeletonSyncService.GENERATED_HEADER +
                '\nquestions: []\n', 'UTF-8')
        assertEquals([total: 5, updated: 5], service.sync(root, fixtureSchemas(root)))
        assertFalse(oldQuiz.exists())
        assertFalse(oldInterview.exists())
        assertTrue(new File(root, 'project-build/skeleton/quiz/quiz.yml').isFile())
        assertTrue(new File(root, 'project-build/skeleton/interview/interview.yml').isFile())
        assertEquals([total: 5, updated: 0], service.sync(root, fixtureSchemas(root)))
    }

    @Test
    void migratesOnlyGeneratedSharedReferenceSkeleton() {
        File root = temp.newFolder('old-shared-reference')
        prepareContract(root)
        def service = new ContractSkeletonSyncService(Logging.getLogger(getClass()))
        File oldReference = new File(root, 'project-build/skeleton/reference/references.yml')
        assertTrue(oldReference.parentFile.mkdirs())
        String manuallyAuthored = 'references:\n  - title: Human\n    url: https://example.org\n'
        oldReference.setText(manuallyAuthored, 'UTF-8')
        try {
            service.sync(root, fixtureSchemas(root))
            fail('Expected manual reference protection')
        } catch (GradleException expected) {
            assertTrue(expected.message.contains('Refusing to remove non-generated'))
        }
        assertEquals(manuallyAuthored, oldReference.getText('UTF-8'))
        assertFalse(new File(root, 'project-build/skeleton/reference/vi/references.yml').exists())

        oldReference.setText(ContractSkeletonSyncService.GENERATED_HEADER +
                '\n# language: shared\nreferences: []\n', 'UTF-8')
        assertEquals([total: 5, updated: 5], service.sync(root, fixtureSchemas(root)))
        assertFalse(oldReference.exists())
        assertTrue(new File(root, 'project-build/skeleton/reference/vi/references.yml').isFile())
        assertTrue(new File(root, 'project-build/skeleton/reference/en/references.yml').isFile())
    }

    private static void prepareContract(File root) {
        File schemas = fixtureSchemas(root)
        assertTrue(schemas.mkdirs())
        write(new File(schemas, 'common.schema.json'), ['$defs': [:]])
        for (String name in ['quiz', 'interview', 'roadmap']) {
            String key = name == 'roadmap' ? 'roadmap' : 'questions'
            write(new File(schemas, "${name}.schema.json"), [
                    type: 'object',
                    'x-description': [vi: 'Nội dung tác giả', en: 'Authoring contract'],
                    properties: [(key): [
                            type: 'array', default: [],
                            items: [type: 'object', required: ['title'],
                                    properties: [title: [type: 'string', default: '',
                                            'x-description': [vi: 'Tên', en: 'Title']]]
                            ]
                    ]]
            ])
        }
        write(new File(schemas, 'reference.schema.json'), [
                type: 'object',
                description: 'reference/references.yml, validated after YAML parsing.',
                required: ['references'],
                properties: [references: [
                        type: 'array',
                        items: [type: 'object', required: ['title', 'url'],
                                properties: [
                                        title: [type: 'string', description: 'Reference title'],
                                        url: [type: 'string', description: 'Reference URL'],
                                        description: [type: 'string']
                                ]]
                ]]
        ])
    }

    private static File fixtureSchemas(File root) {
        return new File(root, 'test-fixtures/schemas')
    }

    private static void write(File file, Map json) {
        file.setText(JsonOutput.prettyPrint(JsonOutput.toJson(json)), 'UTF-8')
    }
}
