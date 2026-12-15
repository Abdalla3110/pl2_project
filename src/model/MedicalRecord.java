package model;

import java.time.LocalDate;

public class MedicalRecord {
    private String recordId;
    private String patientId;
    private String doctorId;
    private LocalDate visitDate;
    private String symptoms;
    private String diagnosis;

    public MedicalRecord(String recordId, String patientId, String doctorId,
                         LocalDate visitDate, String symptoms, String diagnosis) {
        this.recordId = recordId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.visitDate = visitDate;
        this.symptoms = symptoms;
        this.diagnosis = diagnosis;
    }

    public String getRecordId() {
        return recordId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public LocalDate getVisitDate() {
        return visitDate;
    }

    public void setVisitDate(LocalDate visitDate) {
        this.visitDate = visitDate;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String toFileLine() {
        return escape(recordId) + ";" +
               escape(patientId) + ";" +
               escape(doctorId) + ";" +
               visitDate.toString() + ";" +
               escape(symptoms) + ";" +
               escape(diagnosis);
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace(";", ",").replace("|", "/").replace("\n", " ");
    }
}
