CREATE TABLE IF NOT EXISTS Patient (
                            patientID TEXT PRIMARY KEY,
                            firstName TEXT NOT NULL,
                            lastName TEXT NOT NULL,
                            dateOfBirth TEXT NOT NULL,
                            phoneNumber TEXT NOT NULL,
                            insuranceNumber TEXT,
                            insuranceType TEXT
                        );
PRAGMA foreign_keys = ON;
CREATE TABLE IF NOT EXISTS MedicalSpeciality (specialtyID TEXT PRIMARY KEY, specialtyName TEXT NOT NULL UNIQUE COLLATE NOCASE);
CREATE TABLE IF NOT EXISTS HealthcareProfessional (professionalID TEXT PRIMARY KEY, firstName TEXT NOT NULL, lastName TEXT NOT NULL, title TEXT NOT NULL, specialtyID TEXT NOT NULL REFERENCES MedicalSpeciality(specialtyID), type TEXT NOT NULL, UNIQUE(firstName, lastName));
CREATE TABLE IF NOT EXISTS ClinicLocation (locationID TEXT PRIMARY KEY, address TEXT NOT NULL UNIQUE COLLATE NOCASE);
CREATE TABLE IF NOT EXISTS Professional_Schedule (scheduleID TEXT PRIMARY KEY, professionalID TEXT NOT NULL REFERENCES HealthcareProfessional(professionalID), locationID TEXT NOT NULL REFERENCES ClinicLocation(locationID), UNIQUE(professionalID, locationID));
CREATE TABLE IF NOT EXISTS MedicalService (serviceID TEXT PRIMARY KEY, serviceName TEXT NOT NULL UNIQUE COLLATE NOCASE, referralRequired INTEGER NOT NULL CHECK(referralRequired IN (0,1)));
CREATE TABLE IF NOT EXISTS Availability (availabilityID TEXT PRIMARY KEY, scheduleID TEXT NOT NULL REFERENCES Professional_Schedule(scheduleID), date TEXT NOT NULL, startTime TEXT NOT NULL, endTime TEXT NOT NULL, CHECK(startTime < endTime), UNIQUE(scheduleID, date, startTime, endTime));
CREATE TABLE IF NOT EXISTS Referral (referralID TEXT PRIMARY KEY, patientID TEXT NOT NULL REFERENCES Patient(patientID), referringProfessionalID TEXT NOT NULL REFERENCES HealthcareProfessional(professionalID), targetProfessionalID TEXT REFERENCES HealthcareProfessional(professionalID), targetSpecialtyID TEXT REFERENCES MedicalSpeciality(specialtyID), priority TEXT NOT NULL, clinicalReason TEXT NOT NULL, status TEXT NOT NULL, CHECK((targetProfessionalID IS NOT NULL) != (targetSpecialtyID IS NOT NULL)));
CREATE TABLE IF NOT EXISTS Appointment (appointmentID TEXT PRIMARY KEY, patientID TEXT NOT NULL REFERENCES Patient(patientID), professionalID TEXT NOT NULL REFERENCES HealthcareProfessional(professionalID), locationID TEXT NOT NULL REFERENCES ClinicLocation(locationID), serviceID TEXT NOT NULL REFERENCES MedicalService(serviceID), availabilityID TEXT NOT NULL REFERENCES Availability(availabilityID), referralID TEXT REFERENCES Referral(referralID), status TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS Resource (resourceID TEXT PRIMARY KEY, resourceName TEXT NOT NULL UNIQUE COLLATE NOCASE, resourceType TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS ResourceAvailability (resourceID TEXT NOT NULL REFERENCES Resource(resourceID), date TEXT NOT NULL, startTime TEXT NOT NULL, endTime TEXT NOT NULL, CHECK(startTime < endTime), PRIMARY KEY(resourceID, date, startTime, endTime));
CREATE TABLE IF NOT EXISTS Service_Resource (serviceID TEXT NOT NULL REFERENCES MedicalService(serviceID), resourceID TEXT NOT NULL REFERENCES Resource(resourceID), PRIMARY KEY(serviceID, resourceID));
CREATE TABLE IF NOT EXISTS Appointment_Resource (appointmentID TEXT NOT NULL REFERENCES Appointment(appointmentID), resourceID TEXT NOT NULL REFERENCES Resource(resourceID), PRIMARY KEY(appointmentID, resourceID));
CREATE TABLE IF NOT EXISTS ClinicalRecord (recordID TEXT PRIMARY KEY, patientID TEXT NOT NULL UNIQUE REFERENCES Patient(patientID));
CREATE TABLE IF NOT EXISTS Consultation (consultationID TEXT PRIMARY KEY, appointmentID TEXT NOT NULL UNIQUE REFERENCES Appointment(appointmentID), recordID TEXT NOT NULL REFERENCES ClinicalRecord(recordID), observations TEXT NOT NULL, diagnoses TEXT NOT NULL, treatmentRecommendation TEXT NOT NULL, followUpRequirements TEXT NOT NULL, additionalInformation TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS WaitlistEntry (entryID TEXT PRIMARY KEY, patientID TEXT NOT NULL REFERENCES Patient(patientID), professionalID TEXT REFERENCES HealthcareProfessional(professionalID), specialityID TEXT REFERENCES MedicalSpeciality(specialtyID), entryType TEXT NOT NULL, priority INTEGER NOT NULL CHECK(priority BETWEEN 1 AND 3), status TEXT NOT NULL, dateFrom TEXT NOT NULL, dateTo TEXT NOT NULL, CHECK(dateFrom <= dateTo));
CREATE TABLE IF NOT EXISTS PatientArrival (appointmentID TEXT PRIMARY KEY REFERENCES Appointment(appointmentID), arrivedAt TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS ActivityLog (activityID INTEGER PRIMARY KEY, actor TEXT NOT NULL, action TEXT NOT NULL, recordID TEXT NOT NULL, recordedAt TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP);
INSERT OR IGNORE INTO MedicalService(serviceID, serviceName, referralRequired) VALUES ('MS1','General consultation',0), ('MS2','Specialist consultation',1) ;
INSERT INTO Patient VALUES ('P-old', 'Legacy', 'Patient', '1990-01-01', '5145550000', NULL, NULL);
INSERT INTO MedicalSpeciality VALUES ('SP-old', 'Cardiology');
INSERT INTO HealthcareProfessional VALUES ('HP-old', 'Legacy', 'Doctor', 'Dr', 'SP-old', 'Specialist');
INSERT INTO ClinicLocation VALUES ('CL-old', 'Main Clinic');
INSERT INTO Professional_Schedule VALUES ('SCH-old', 'HP-old', 'CL-old');
INSERT INTO Availability VALUES ('AV-old', 'SCH-old', '2030-01-15', '09:00', '09:30');
INSERT INTO Referral VALUES ('R-old', 'P-old', 'HP-old', NULL, 'SP-old', 'normal', 'Review', 'approved');
INSERT INTO Appointment VALUES ('AP-old', 'P-old', 'HP-old', 'CL-old', 'MS2', 'AV-old', 'R-old', 'confirmed');
INSERT INTO Resource VALUES ('RE-old', 'Room 1', 'Room');
INSERT INTO ResourceAvailability VALUES ('RE-old', '2030-01-15', '08:00', '12:00');
INSERT INTO Service_Resource VALUES ('MS2', 'RE-old');
INSERT INTO Appointment_Resource VALUES ('AP-old', 'RE-old');
INSERT INTO ClinicalRecord VALUES ('CR-old', 'P-old');
INSERT INTO Consultation VALUES ('CO-old', 'AP-old', 'CR-old', 'Stable', 'Diagnosis', 'Treatment', 'Review in two weeks', 'Notes');
INSERT INTO WaitlistEntry VALUES ('W-old', 'P-old', 'HP-old', NULL, 'professional', 3, 'waiting', '2030-02-01', '2030-02-02');
