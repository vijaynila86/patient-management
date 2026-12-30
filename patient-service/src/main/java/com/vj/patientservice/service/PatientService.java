package com.vj.patientservice.service;

import com.vj.patientservice.dto.PatientRequestDTO;
import com.vj.patientservice.dto.PatientResponseDTO;
import com.vj.patientservice.exception.EmailAlreadyExistsException;
import com.vj.patientservice.exception.PatientNotFoundException;
import com.vj.patientservice.grpc.BillingServiceGRPCClient;
import com.vj.patientservice.kafka.KafkaProducer;
import com.vj.patientservice.mapper.PatientMapper;
import com.vj.patientservice.model.Patient;
import com.vj.patientservice.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PatientService {

    private PatientRepository patientRepository;
    private BillingServiceGRPCClient billingServiceGRPCClient;
    private KafkaProducer kafkaProducer;

    public PatientService (PatientRepository patientRepository, BillingServiceGRPCClient billingServiceGRPCClient, KafkaProducer kafkaProducer){
        this.patientRepository = patientRepository;
        this.billingServiceGRPCClient = billingServiceGRPCClient;
        this.kafkaProducer = kafkaProducer;
    }

    public List<PatientResponseDTO> getPatients(){
        List<Patient> patients = patientRepository.findAll();
        return patients.stream().map(PatientMapper::toDTO).toList();
    }

    public PatientResponseDTO createPatient(PatientRequestDTO patientRequestDTO){
        if(patientRepository.existsByEmail(patientRequestDTO.getEmail())){
            throw new EmailAlreadyExistsException("Patient with this email already exists "+patientRequestDTO.getEmail());
        }
        Patient patient = patientRepository.save(PatientMapper.toModel(patientRequestDTO));

        billingServiceGRPCClient.createBillingAccount(patient.getId().toString(), patient.getName(), patient.getEmail());
        kafkaProducer.sendEvent(patient);

        return PatientMapper.toDTO(patient);
    }

    public PatientResponseDTO updatePatient(UUID id, PatientRequestDTO patientRequestDTO){
        Patient patient = patientRepository.findById(id).orElseThrow(()-> new PatientNotFoundException("Patient not found with this ID "+ id));
        if(patientRepository.existsByEmailAndIdNot(patientRequestDTO.getEmail(), id)){
            throw new EmailAlreadyExistsException("Patient with this email already exists "+patientRequestDTO.getEmail());
        }
        patient.setName(patientRequestDTO.getName());
        patient.setAddress(patientRequestDTO.getAddress());
        patient.setEmail(patientRequestDTO.getEmail());
        patient.setDateOfBirth(LocalDate.parse(patientRequestDTO.getDateOfBirth()));

        Patient updatedPatient = patientRepository.save(patient);
        return PatientMapper.toDTO(updatedPatient);

    }

    public void deletePatient(UUID id){
        patientRepository.findById(id).orElseThrow(()-> new PatientNotFoundException("Patient not found with this ID "+ id));
        patientRepository.deleteById(id);
    }
}

