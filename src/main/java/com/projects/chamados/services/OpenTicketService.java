package com.projects.chamados.services;

import com.projects.chamados.dtos.inputs.OpenTicketInputDTO;
import com.projects.chamados.dtos.outputs.OpenTicketListOutputDTO;
import com.projects.chamados.dtos.outputs.OpenTicketOutputDTO;
import com.projects.chamados.enums.OpenTicketStatus;
import com.projects.chamados.exceptions.BadRequestException;
import com.projects.chamados.exceptions.ConflictException;
import com.projects.chamados.exceptions.NotFoundException;
import com.projects.chamados.models.OpenTicket;
import com.projects.chamados.repositories.OpenTicketRepository;
import com.projects.chamados.utils.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Service
public class OpenTicketService {
    @Autowired
    private OpenTicketRepository openTicketRepository;
    @Autowired
    private EquipmentService equipmentService;
    @Autowired
    private TechnicianService technicianService;
    @Autowired
    private EmailUrlBuilderService emailUrlBuilderService;

    private OpenTicket findIfExists(UUID openTicketId) {
        return this.openTicketRepository.findById(openTicketId).orElseThrow(() -> new NotFoundException(Constants.OPEN_TICKET_NOT_FOUND));
    }

    private void findIfIdChamadoAlreadyExists(String idChamado) {
        boolean exists = this.openTicketRepository.existsByIdChamado(idChamado);

        if (exists) throw new ConflictException(Constants.ID_CHAMADO_ALREADY_EXISTS);
    }

    private void validateEndDateAndEndTimeFieldsByOpenTicketStatus(LocalDate endDate, LocalTime endTime, OpenTicketStatus opentTicketStatus) {
        boolean endDateOrEndTimeIsNull = endDate == null || endTime == null;
        boolean endDateOrEndTimeIsNotNull = endDate != null || endTime != null;

        boolean isInvalid = (endDateOrEndTimeIsNull && opentTicketStatus == OpenTicketStatus.COMPLETED) || (endDateOrEndTimeIsNotNull && opentTicketStatus == OpenTicketStatus.IN_PROGRESS);

        if (isInvalid) throw new BadRequestException(Constants.CHECK_THE_END_DATE_AND_END_TIME_FIELDS);
    }

    public OpenTicketListOutputDTO listAllBySearch(String searchTerm, Pageable pageable) {
        var openTicketList = this.openTicketRepository
                .findByIdChamadoContainingIgnoreCaseOrEquipment_IdSefitContainingIgnoreCaseOrderByIdChamadoDesc(searchTerm, searchTerm, pageable)
                .map(openTicket -> {
                        String emailUrl = this.emailUrlBuilderService.buildUrl(openTicket, openTicket.getEquipment());
                       return new OpenTicketOutputDTO(openTicket, emailUrl);
                }
                );

        return new OpenTicketListOutputDTO(openTicketList);
    }

    public OpenTicketOutputDTO create(OpenTicketInputDTO openTicket) {
        this.findIfIdChamadoAlreadyExists(openTicket.idChamado());
        this.validateEndDateAndEndTimeFieldsByOpenTicketStatus(openTicket.endDate(), openTicket.endTime(), openTicket.status());

        var authenticatedTechnician = this.technicianService.findAuthenticated();
        var equipment = this.equipmentService.findIfExists(openTicket.equipmentId());

        var createdOpenTicket = new OpenTicket();
        createdOpenTicket.setIdChamado(openTicket.idChamado());
        createdOpenTicket.setStatus(openTicket.status());
        createdOpenTicket.setIncident(openTicket.incident());
        createdOpenTicket.setStartDate(openTicket.startDate());
        createdOpenTicket.setStartTime(openTicket.startTime());
        createdOpenTicket.setEndDate(openTicket.endDate());
        createdOpenTicket.setEndTime(openTicket.endTime());
        createdOpenTicket.setObservations(openTicket.observations());

        createdOpenTicket.setOpenedBy(authenticatedTechnician);
        createdOpenTicket.setFinishedBy(openTicket.status() == OpenTicketStatus.COMPLETED ? authenticatedTechnician : null);
        createdOpenTicket.setEquipment(equipment);

        this.openTicketRepository.save(createdOpenTicket);

        String emailUrl = this.emailUrlBuilderService.buildUrl(createdOpenTicket, createdOpenTicket.getEquipment());

        return new OpenTicketOutputDTO(createdOpenTicket, emailUrl);
    }

    public OpenTicketOutputDTO updateById(UUID openTicketId, OpenTicketInputDTO openTicket) {
        var updatedOpenTicket = this.findIfExists(openTicketId);

        if (!updatedOpenTicket.getIdChamado().equals(openTicket.idChamado())) {
            this.findIfIdChamadoAlreadyExists(openTicket.idChamado());
        }

        this.validateEndDateAndEndTimeFieldsByOpenTicketStatus(openTicket.endDate(), openTicket.endTime(), openTicket.status());

        var equipment = this.equipmentService.findIfExists(openTicket.equipmentId());

        // mantém quem finalizou caso o chamado já esteja finalizado; registra o técnico autenticado na finalização
        boolean isBeingCompleted = openTicket.status() == OpenTicketStatus.COMPLETED
                && updatedOpenTicket.getStatus() != OpenTicketStatus.COMPLETED;

        if (isBeingCompleted) {
            updatedOpenTicket.setFinishedBy(this.technicianService.findAuthenticated());
        } else if (openTicket.status() == OpenTicketStatus.IN_PROGRESS) {
            updatedOpenTicket.setFinishedBy(null);
        }

        updatedOpenTicket.setIdChamado(openTicket.idChamado());
        updatedOpenTicket.setStatus(openTicket.status());
        updatedOpenTicket.setIncident(openTicket.incident());
        updatedOpenTicket.setStartDate(openTicket.startDate());
        updatedOpenTicket.setStartTime(openTicket.startTime());
        updatedOpenTicket.setEndDate(openTicket.endDate());
        updatedOpenTicket.setEndTime(openTicket.endTime());
        updatedOpenTicket.setObservations(openTicket.observations());
        updatedOpenTicket.setEquipment(equipment);

        this.openTicketRepository.save(updatedOpenTicket);

        String emailUrl = this.emailUrlBuilderService.buildUrl(updatedOpenTicket, updatedOpenTicket.getEquipment());

        return new OpenTicketOutputDTO(updatedOpenTicket, emailUrl);
    }

    public void deleteById(UUID openTicketId) {
        this.findIfExists(openTicketId);

        this.openTicketRepository.deleteById(openTicketId);
    }
}
