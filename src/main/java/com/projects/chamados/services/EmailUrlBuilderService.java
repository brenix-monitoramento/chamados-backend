package com.projects.chamados.services;

import com.projects.chamados.enums.OpenTicketStatus;
import com.projects.chamados.models.Equipment;
import com.projects.chamados.models.OpenTicket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmailUrlBuilderService {
     private final String outlookDomainUrl = "https://outlook.office365.com/mail/deeplink/compose?";

     @Value("${email.recipient.address}")
     private String emailRecipientAddress;

     @Value("${email.carbon.copy.address.list}")
     private List<String> emailCarbonCopyAddressList;

     private StringBuilder buildEmailSubject(String idChamado){
          StringBuilder sb = new StringBuilder();
          sb.append("[SEEC] - SUPORTE - ID: ");
          sb.append(idChamado);
          sb.append(" - SEFIT");

          return sb;
     }

     private StringBuilder buildEmailBody(OpenTicket openTicket, Equipment opentTicketEquipment){
          StringBuilder sb = new StringBuilder();
          boolean isOpenTicketCompleted = openTicket.getStatus().equals(OpenTicketStatus.COMPLETED);

          sb.append("ID Chamado: ");
          sb.append(openTicket.getIdChamado());
          sb.append(" | ");
          sb.append(opentTicketEquipment.getLocation() + "\n");

          sb.append("Tipo de Equipamento/Serviço: ");
          sb.append(opentTicketEquipment.getType() + "\n");
          sb.append("Código do Equipamento: ");
          sb.append(opentTicketEquipment.getType() + "\n");
          sb.append("Status: ");
          sb.append(openTicket.getStatus() + "\n\n");

          sb.append("Ocorrência: ");
          sb.append(openTicket.getIncident() + "\n");
          sb.append("Data início: ");
          sb.append(openTicket.getStartDate() + "\n");
          sb.append("Hora início: ");
          sb.append(openTicket.getStartTime() + "\n");

          if(isOpenTicketCompleted){
               sb.append("Data fim: ");
               sb.append(openTicket.getEndDate() + "\n");
               sb.append("Hora fim: ");
               sb.append(openTicket.getEndTime() + "\n\n");

               sb.append("Observações: ");
               sb.append(openTicket.getObservations());
          }

          return sb;
     }


     public String buildUrl(OpenTicket openTicket, Equipment opentTicketEquipment){
          StringBuilder url = new StringBuilder();
          StringBuilder emailSubject = this.buildEmailSubject(openTicket.getIdChamado());
          StringBuilder emailBody = this.buildEmailBody(openTicket, opentTicketEquipment);

          url.append(this.outlookDomainUrl);
          url.append("to=");
          url.append(this.emailRecipientAddress);
          url.append("&cc=");
          url.append(String.join(",", this.emailCarbonCopyAddressList));
          url.append("&subject=");
          url.append(emailSubject);
          url.append("&body=");
          url.append(emailBody);

          return url.toString();
     }
}
