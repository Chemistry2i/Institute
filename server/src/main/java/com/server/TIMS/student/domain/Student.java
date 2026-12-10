package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "students", uniqueConstraints = {
    @UniqueConstraint(name = "uq_students_institution_number", columnNames = {"institution_id", "student_number"}),
    @UniqueConstraint(name = "uq_students_institution_email", columnNames = {"institution_id", "email"})
})
public class Student extends InstitutionScopedEntity {
    @Column(name = "student_number", nullable = false, length = 30)
    private String studentNumber;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(name = "middle_name", length = 80)
    private String middleName;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(name = "programme_id", nullable = false, length = 36)
    private UUID programmeId;

    @Column(name = "campus_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID campusId;

    @Column(name = "account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "person_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID personId;

    @Column(name = "admission_year", nullable = false)
    private int admissionYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentStatus status = StudentStatus.ACTIVE;

    @Column(length = 40)
    private String phone;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(length = 40)
    private String gender;

    @Column(length = 80)
    private String nationality;

    @Column(length = 100)
    private String district;

    @Column(name = "study_mode", length = 30)
    private String studyMode;

    @Column(name = "postal_address", length = 300)
    private String address;

    @Column(name = "next_of_kin_name", length = 250)
    private String nextOfKinName;

    @Column(name = "next_of_kin_relationship", length = 40)
    private String nextOfKinRelationship;

    @Column(name = "next_of_kin_phone", length = 40)
    private String nextOfKinPhone;

    @Column(name = "next_of_kin_email", length = 180)
    private String nextOfKinEmail;

    protected Student() {
    }

    public Student(String studentNumber, String firstName, String lastName, String email, UUID programmeId, int admissionYear) {
        this.studentNumber = studentNumber;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.programmeId = programmeId;
        this.admissionYear = admissionYear;
    }

    public String getStudentNumber() { return studentNumber; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getMiddleName() { return middleName; }
    public String getEmail() { return email; }
    public UUID getProgrammeId() { return programmeId; }
    public UUID getCampusId() { return campusId; }
    public UUID getAccountId() { return accountId; }
    public UUID getPersonId() { return personId; }
    public int getAdmissionYear() { return admissionYear; }
    public StudentStatus getStatus() { return status; }
    public String getPhone() { return phone; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public String getNationality() { return nationality; }
    public String getDistrict() { return district; }
    public String getStudyMode() { return studyMode; }
    public String getAddress() { return address; }
    public String getNextOfKinName() { return nextOfKinName; }
    public String getNextOfKinRelationship() { return nextOfKinRelationship; }
    public String getNextOfKinPhone() { return nextOfKinPhone; }
    public String getNextOfKinEmail() { return nextOfKinEmail; }

    public void changeStatus(StudentStatus status) {
        this.status = status;
    }

    public void changeProgramme(UUID programmeId) {
        this.programmeId = programmeId;
    }

    public void assignCampus(UUID campusId) {
        this.campusId = java.util.Objects.requireNonNull(campusId, "campusId");
    }

    public void linkAccount(UUID accountId) {
        if (this.accountId != null) throw new IllegalStateException("Student already has a linked account");
        this.accountId = java.util.Objects.requireNonNull(accountId, "accountId");
    }

    public void linkPerson(UUID personId) {
        this.personId = java.util.Objects.requireNonNull(personId, "personId");
    }

    public void unlinkAccount() {
        if (this.accountId == null) throw new IllegalStateException("Student has no linked account");
        this.accountId = null;
    }

    public void updateProfile(String phone, LocalDate dateOfBirth, String gender, String address,
                              String nextOfKinName, String nextOfKinRelationship,
                              String nextOfKinPhone, String nextOfKinEmail) {
        this.phone = phone;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.address = address;
        this.nextOfKinName = nextOfKinName;
        this.nextOfKinRelationship = nextOfKinRelationship;
        this.nextOfKinPhone = nextOfKinPhone;
        this.nextOfKinEmail = nextOfKinEmail;
    }

    public void updateAdmissionProfile(String middleName, String nationality, String district, String studyMode) {
        this.middleName = middleName;
        this.nationality = nationality;
        this.district = district;
        this.studyMode = studyMode;
    }

    public void applyProfileChange(String fieldName, String value) {
        if (fieldName == null || value == null) return;
        switch (fieldName.trim().toUpperCase()) {
            case "PHONE" -> this.phone = value;
            case "ADDRESS" -> this.address = value;
            case "NEXT_OF_KIN_NAME", "EMERGENCY_CONTACT" -> this.nextOfKinName = value;
            case "NEXT_OF_KIN_PHONE" -> this.nextOfKinPhone = value;
            case "NEXT_OF_KIN_EMAIL" -> this.nextOfKinEmail = value;
            case "FIRST_NAME" -> this.firstName = value;
            case "LAST_NAME" -> this.lastName = value;
            default -> { }
        }
    }
}
