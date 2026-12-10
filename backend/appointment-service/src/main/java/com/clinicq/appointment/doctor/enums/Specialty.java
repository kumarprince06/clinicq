package com.clinicq.appointment.doctor.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Specialty {
    // Primary care
    GENERAL_PHYSICIAN("General Physician"),
    FAMILY_MEDICINE("Family Medicine"),
    INTERNAL_MEDICINE("Internal Medicine"),
    GERIATRICS("Geriatrics"),

    // Children
    PEDIATRICS("Paediatrics"),
    NEONATOLOGY("Neonatology"),
    PEDIATRIC_SURGERY("Paediatric Surgery"),

    // Women's health
    OBSTETRICS_GYNECOLOGY("Obstetrics & Gynaecology"),
    INFERTILITY("Infertility / IVF"),

    // Heart, lungs, blood
    CARDIOLOGY("Cardiology"),
    CARDIOTHORACIC_SURGERY("Cardiothoracic Surgery"),
    PULMONOLOGY("Pulmonology"),
    HEMATOLOGY("Haematology"),

    // Hormones and metabolism
    DIABETOLOGY("Diabetology"),
    ENDOCRINOLOGY("Endocrinology"),

    // Digestive, kidney, urinary
    GASTROENTEROLOGY("Gastroenterology"),
    HEPATOLOGY("Hepatology"),
    NEPHROLOGY("Nephrology"),
    UROLOGY("Urology"),

    // Brain and nerves
    NEUROLOGY("Neurology"),
    NEUROSURGERY("Neurosurgery"),

    // Bones, joints, muscles
    ORTHOPEDICS("Orthopaedics"),
    RHEUMATOLOGY("Rheumatology"),
    SPORTS_MEDICINE("Sports Medicine"),
    PHYSIOTHERAPY("Physiotherapy"),

    // Skin, eyes, ENT
    DERMATOLOGY("Dermatology"),
    TRICHOLOGY("Trichology"),
    OPHTHALMOLOGY("Ophthalmology"),
    ENT("ENT"),

    // Cancer and immunity
    ONCOLOGY("Oncology"),
    ALLERGY_IMMUNOLOGY("Allergy & Immunology"),
    INFECTIOUS_DISEASES("Infectious Diseases"),

    // Surgery
    GENERAL_SURGERY("General Surgery"),
    PLASTIC_SURGERY("Plastic & Cosmetic Surgery"),
    VASCULAR_SURGERY("Vascular Surgery"),

    // Mental health
    PSYCHIATRY("Psychiatry"),
    PSYCHOLOGY("Psychology / Counselling"),

    // Dental
    DENTISTRY("Dentistry"),
    ORTHODONTICS("Orthodontics"),

    // Allied health
    DIETETICS("Dietetics & Nutrition"),
    SPEECH_THERAPY("Speech Therapy"),
    PAIN_MANAGEMENT("Pain Management"),

    // AYUSH
    AYURVEDA("Ayurveda"),
    HOMEOPATHY("Homeopathy"),
    UNANI("Unani"),
    SIDDHA("Siddha"),
    YOGA_NATUROPATHY("Yoga & Naturopathy");


    private final String displayName;
}
