package org.openmrs.maven.plugins.utility;

import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.ComparableVersion;
import org.apache.maven.repository.legacy.metadata.ArtifactMetadataRetrievalException;
import org.openmrs.maven.plugins.model.Artifact;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Created by user on 27.05.16.
 */
public class VersionsHelper {

    public static final String NO_VERSION_AVAILABLE_MSG = "No version is available in remote repositories!";

    private static final Pattern SNAPSHOT_PATTERN = Pattern.compile("^\\d+\\.\\d+\\.\\d+-SNAPSHOT$");

    private final MavenEnvironment mavenEnvironment;

    public VersionsHelper(MavenEnvironment mavenEnvironment) {
        this.mavenEnvironment = mavenEnvironment;
    }

    private List<ArtifactVersion> getVersions(Artifact artifact) {
        try {
            return mavenEnvironment.getArtifactMetadataSource().retrieveAvailableVersions(
                    mavenEnvironment.getArtifactFactory().createArtifact(
                            artifact.getGroupId(),
                            artifact.getArtifactId(),
                            artifact.getVersion(),
                            "", ""),
                    mavenEnvironment.getMavenSession().getLocalRepository(),
                    mavenEnvironment.getMavenProject().getRemoteArtifactRepositories()
            );
        } catch (ArtifactMetadataRetrievalException e) {
            //TODO
            return Collections.emptyList();
        }
    }

    private void sortDescending(List<ArtifactVersion> versions) {
        versions.sort((v1, v2) -> new ComparableVersion(v2.toString()).compareTo(new ComparableVersion(v1.toString())));
    }

    /**
     * @param artifact the Maven artifact to get the latest released version of
     * @return latest released version. if none is available, return snapshot. If list is empty, returns error message
     */
    public String getLatestReleasedVersion(Artifact artifact) {
        return getLatestReleasedVersion(getVersions(artifact));
    }

    /**
     * @param artifact the Maven artifact to get the latest snapshot version of
     * @return latest snapshot. If list is empty, returns error message
     */
    public String getLatestSnapshotVersion(Artifact artifact) {
        return getLatestSnapshotVersion(getVersions(artifact));
    }

    public String getLatestSnapshotVersion(List<ArtifactVersion> versions) {
        sortDescending(versions);
        for(ArtifactVersion version : versions){
            if (version.toString().contains("SNAPSHOT")) {
                return version.toString();
            }
        }
        return NO_VERSION_AVAILABLE_MSG;
    }

    public String getLatestReleasedVersion(List<ArtifactVersion> versions){
        sortDescending(versions);
        ArtifactVersion lastSnapshot = null;
        for (ArtifactVersion version : versions) {
            if(version.getQualifier() == null)
                return version.toString();
            else if (lastSnapshot == null){
                lastSnapshot = version;
            }
        }

        // no releases, return snapshot
        if (lastSnapshot != null) {
            return lastSnapshot.toString();
        }

        // no releases nor snapshots, return any last version
        return NO_VERSION_AVAILABLE_MSG;
    }

    /**
     * @param artifact the Maven artifact to get the latest released version of
     * @param majorVersion the major version line to restrict the search to
     * @return latest released version in that major version line, or null if none is available.
     * Unlike {@link #getLatestReleasedVersion(Artifact)}, this never falls back to a SNAPSHOT.
     */
    public String getLatestReleasedVersion(Artifact artifact, int majorVersion) {
        return getLatestReleasedVersion(getVersions(artifact), majorVersion);
    }

    public String getLatestReleasedVersion(List<ArtifactVersion> versions, int majorVersion) {
        return versions.stream()
                .filter(v -> v.getMajorVersion() == majorVersion && v.getQualifier() == null)
                .map(ArtifactVersion::toString)
                .max((v1, v2) -> new ComparableVersion(v1).compareTo(new ComparableVersion(v2)))
                .orElse(null);
    }

    /**
     * @param artifact the artifact to get the suggested versions for
     * @param maxReleases upper limit of number of releases
     * @return list of suggested versions
     */
    public List<String> getSuggestedVersions(Artifact artifact, Integer maxReleases){
        return getSuggestedVersions(getVersions(artifact), maxReleases);
    }

    public List<String> getSuggestedVersions(List<ArtifactVersion> allVersions, Integer maxSize) {
        if(allVersions.isEmpty()){
            return Collections.emptyList();
        }

        // Filter out invalid snapshots before sorting and processing
        List<ArtifactVersion> filteredVersions = new ArrayList<>();
        for (ArtifactVersion version : allVersions) {
            if (!isSnapshot(version) || SNAPSHOT_PATTERN.matcher(version.toString()).matches()) {
                filteredVersions.add(version);
            }
        }
        if(filteredVersions.isEmpty()){
            return Collections.emptyList();
        }
        sortDescending(filteredVersions);
        List<String> advices = new ArrayList<>();
        
        boolean secondSnaphotAdded = false;

        //add first element
        advices.add(filteredVersions.get(0).toString());
        ArtifactVersion previous = filteredVersions.get(0);
        //start from second element
        for (int i=1; i<filteredVersions.size(); i++) {
            ArtifactVersion version = filteredVersions.get(i);
            if (!isSnapshot(version)) {
                //add all releases unless there is already a later release with the same major.minor version
                if (!equalMinorAndMajor(previous, version) || isSnapshot(previous)) {
                    advices.add(version.toString());
                    previous = version;
                }
            }
            else {
                //only add one snapshot prior to the latest snapshot
                if (!equalMinorAndMajor(previous, version) && !secondSnaphotAdded) {
                    advices.add(version.toString());
                    secondSnaphotAdded = true;
                }
            }
        }
        if (maxSize != null && advices.size() > maxSize) {
            advices = advices.subList(0, maxSize);
        }
        return advices;
    }

    private boolean equalMinorAndMajor(ArtifactVersion left, ArtifactVersion right){
        return left.getMajorVersion() == right.getMajorVersion() && left.getMinorVersion() == right.getMinorVersion();
    }

    private boolean isSnapshot(ArtifactVersion version){
        return version.getQualifier() != null && version.getQualifier().contains("SNAPSHOT");
    }
}
