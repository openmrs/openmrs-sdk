package org.openmrs.maven.plugins;

import org.apache.maven.model.Model;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

public class CreateProjectIT extends AbstractSdkIT {

    Model model;

    @Before
    public void setup() throws Exception {
        //test pom needs reset after this test, because archetype plugin modifies it
        //overwrite superclass setup to ensure testDirectory is initialized
        super.setup();
        model = getTestPom(testDirectory);
    }

    @After
    public void resetPom() throws Exception {
        saveTestPom(testDirectory, model);
    }

    @Test
    public void createProject_shouldCreateRefappModuleProject() throws Exception{
        addTaskParam("type", "referenceapplication-module");

        addTaskParam("moduleId", "test");
        addTaskParam("moduleName", "Test");
        addTaskParam("moduleDescription", "none");
        addTaskParam("groupId", "org.openmrs.module");
        addTaskParam("version", "1.0.0-SNAPSHOT");
        addTaskParam("javaVersion", "8");

        addAnswer("2.12.0");

        addTaskParam(BATCH_ANSWERS, getAnswers()); //only to set interactive mode to false

        executeTask("create-project");
        assertSuccess();
        assertProjectCreated();
    }

    @Test
    public void createProject_shouldCreateRefappModuleProjectUsingBatchAnswers() throws Exception{
        addAnswer("Reference Application module");
        addAnswer("test");
        addAnswer("Test");
        addAnswer("none");
        addAnswer("org.openmrs.module");
        addAnswer("1.0.0-SNAPSHOT");
        addAnswer("2.12.0");

        executeTask("create-project");
        assertSuccess();
        assertProjectCreated();
        assertThat(getParentVersion(), allOf(startsWith("2."), not("2.0.0"), not(containsString("SNAPSHOT"))));
    }

    @Test
    public void createProject_shouldUseTheGivenParentVersion() throws Exception {
        addTaskParam("type", "platform-module");

        addTaskParam("moduleId", "test");
        addTaskParam("moduleName", "Test");
        addTaskParam("moduleDescription", "none");
        addTaskParam("groupId", "org.openmrs.module");
        addTaskParam("version", "1.0.0-SNAPSHOT");
        addTaskParam("parentVersion", "2.2.0");

        addAnswer("2.7.0");
        addTaskParam(BATCH_ANSWERS, getAnswers()); //only to set interactive mode to false

        executeTask("create-project");
        assertSuccess();
        assertProjectCreated();
        assertThat(getParentVersion(), is("2.2.0"));
    }

    @Test
    public void createProject_shouldRejectRefappVersionBelowMinimum() throws Exception {
        addTaskParam("type", "referenceapplication-module");

        addTaskParam("moduleId", "test");
        addTaskParam("moduleName", "Test");
        addTaskParam("moduleDescription", "none");
        addTaskParam("groupId", "org.openmrs.module");
        addTaskParam("version", "1.0.0-SNAPSHOT");
        addTaskParam("javaVersion", "8");

        addAnswer("2.4.0");
        addAnswer("2.11.0");
        addAnswer("2.12.0");

        addTaskParam(BATCH_ANSWERS, getAnswers());

        executeTask("create-project");
        assertSuccess();
        assertProjectCreated();
    }

    @Test
    public void createProject_shouldCreatePlatformModuleProject() throws Exception{
        addTaskParam("type", "platform-module");

        addTaskParam("moduleId", "test");
        addTaskParam("moduleName", "Test");
        addTaskParam("moduleDescription", "none");
        addTaskParam("groupId", "org.openmrs.module");
        addTaskParam("version", "1.0.0-SNAPSHOT");
        addTaskParam("javaVersion", "8");

        addAnswer("2.7.0");
        addTaskParam(BATCH_ANSWERS, getAnswers()); //only to set interactive mode to false

        executeTask("create-project");
        assertSuccess();
        assertProjectCreated();
    }

    @Test
    public void createProject_shouldCreateContentPackageModuleProject() throws Exception{
        addTaskParam("type", "content-package");

        addTaskParam("moduleId", "test");
        addTaskParam("moduleName", "Test");
        addTaskParam("moduleDescription", "none");
        addTaskParam("groupId", "org.openmrs.content");
        addTaskParam("version", "1.0.0-SNAPSHOT");

        addAnswer("1.0.0");

        addTaskParam(BATCH_ANSWERS, getAnswers()); //only to set interactive mode to false

        executeTask("create-project");
        assertSuccess();
        assertContentPackageCreated();
    }

    @Test
    public void createProject_shouldCreateContentPackageProjectUsingBatchAnswers() throws Exception{
        addAnswer("Content Package");
        addAnswer("test");
        addAnswer("Test");
        addAnswer("none");
        addAnswer("org.openmrs.content");
        addAnswer("1.0.0-SNAPSHOT");
        addAnswer("1.0.0");

        executeTask("create-project");
        assertSuccess();
        assertContentPackageCreated();
    }

    @Test
    public void createProject_shouldRejectPlatformVersionBelowMinimum() throws Exception {
        addTaskParam("type", "platform-module");

        addTaskParam("moduleId", "test");
        addTaskParam("moduleName", "Test");
        addTaskParam("moduleDescription", "none");
        addTaskParam("groupId", "org.openmrs.module");
        addTaskParam("version", "1.0.0-SNAPSHOT");

        addAnswer("2.2.0");
        addAnswer("2.3.0");
        addAnswer("2.4.0");
        addAnswer("2.5.0");

        addTaskParam(BATCH_ANSWERS, getAnswers());

        executeTask("create-project");
        assertSuccess();
        assertProjectCreated();
    }

    private void assertProjectCreated() {
        //check only basic structure of module project and pom existence, not coupled with archetype itself
        assertFilePresent("test");

        assertFilePresent("test", "api");
        assertFilePresent("test", "omod");
        assertFilePresent("test", "pom.xml");
    }

    private String getParentVersion() throws Exception {
        return getTestPom(new File(testDirectory, "test")).getParent().getVersion();
    }

    private void assertContentPackageCreated() {
        assertFilePresent("test");
        assertFilePresent("test", ".github");
        assertFilePresent("test", "configuration");
        assertFilePresent("test", "README.md");
        assertFilePresent("test", "assembly.xml");
        assertFilePresent("test", "content.properties");
        assertFilePresent("test", "pom.xml");
    }
}
