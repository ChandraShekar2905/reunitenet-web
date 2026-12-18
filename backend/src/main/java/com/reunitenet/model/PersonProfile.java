package com.reunitenet.model;

/**
 * Immutable description of a person (Builder pattern - Product).
 * Used by both SurvivorRecord and MissingPersonReport so the same matching logic
 * can compare a family's report with a facility's record.
 */
public final class PersonProfile {
    private final String fullName;
    private final int approxAge;                // -1 = unknown
    private final Gender gender;
    private final String lastKnownLocation;
    private final String physicalDescription;
    private final String photoPath;

    private PersonProfile(Builder b) {          // only the Builder can call this
        this.fullName = b.fullName;
        this.approxAge = b.approxAge;
        this.gender = b.gender;
        this.lastKnownLocation = b.lastKnownLocation;
        this.physicalDescription = b.physicalDescription;
        this.photoPath = b.photoPath;
    }

    public String getFirstName() { return fullName.split("\\s+")[0]; }

    public String getLastName() {
        String[] parts = fullName.split("\\s+");
        return parts.length > 1 ? parts[parts.length - 1] : "";
    }

    public String getFullName()            { return fullName; }
    public int getApproxAge()              { return approxAge; }
    public Gender getGender()              { return gender; }
    public String getLastKnownLocation()   { return lastKnownLocation; }
    public String getPhysicalDescription() { return physicalDescription; }
    public String getPhotoPath()           { return photoPath; }

    @Override
    public String toString() { return fullName + " (" + (approxAge < 0 ? "unknown age" : approxAge) + ")"; }

    /** Builder pattern: step-by-step construction with safe defaults for missing data. */
    public static class Builder {
        private final String fullName;          // required
        private int approxAge = -1;
        private Gender gender = Gender.UNKNOWN;
        private String lastKnownLocation = "";
        private String physicalDescription = "";
        private String photoPath = null;

        public Builder(String fullName) {
            if (fullName == null || fullName.isBlank())
                throw new IllegalArgumentException("Name is required");
            this.fullName = fullName.trim().replaceAll("\\s+", " ");
        }

        public Builder approxAge(int age)            { this.approxAge = age; return this; }
        public Builder gender(Gender g)              { this.gender = g == null ? Gender.UNKNOWN : g; return this; }
        public Builder lastKnownLocation(String l)   { this.lastKnownLocation = l == null ? "" : l.trim(); return this; }
        public Builder physicalDescription(String d) { this.physicalDescription = d == null ? "" : d.trim(); return this; }
        public Builder photoPath(String p)           { this.photoPath = p; return this; }
        public PersonProfile build()                 { return new PersonProfile(this); }
    }
}
