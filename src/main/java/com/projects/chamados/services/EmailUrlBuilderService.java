package com.projects.chamados.services;

import com.projects.chamados.enums.OpenTicketStatus;
import com.projects.chamados.models.Equipment;
import com.projects.chamados.models.OpenTicket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmailUrlBuilderService {
     private final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
     private final DateTimeFormatter hourFormat = DateTimeFormatter.ofPattern("HH:mm");
     private final String delimiterCharacter = "==================================================";

     @Value("${email.recipient.address}")
     private String emailRecipientAddress;

     @Value("${email.carbon.copy.address.list}")
     private List<String> emailCarbonCopyAddressList;

     // URLEncoder troca espaço por "+", que o Outlook não entende como espaço
     private String encode(String value) {
          return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
     }

     private String buildEmailSubject(String idChamado){
          StringBuilder sb = new StringBuilder();
          sb.append("[SEEC] - SUPORTE - ID: ");
          sb.append(idChamado);
          sb.append(" - SEFIT");

          return this.encode(sb.toString());
     }

     private String buildEmailBody(OpenTicket openTicket, Equipment opentTicketEquipment){
          StringBuilder sb = new StringBuilder();
          boolean isOpenTicketCompleted = openTicket.getStatus().equals(OpenTicketStatus.COMPLETED);

          sb.append(this.delimiterCharacter + "\n");
          sb.append("ID Chamado: ");
          sb.append(openTicket.getIdChamado());
          sb.append(" | ");
          sb.append(opentTicketEquipment.getLocation() + "\n");

          sb.append("Tipo de Equipamento/Serviço: ");
          sb.append(opentTicketEquipment.getType() + "\n");
          sb.append("Código do Equipamento: ");
          sb.append(opentTicketEquipment.getIdSefit() + "\n");
          sb.append("Status: ");
          sb.append(openTicket.getStatus().getDescription() + "\n");
          sb.append(this.delimiterCharacter + "\n");

          sb.append("Ocorrência: ");
          sb.append(openTicket.getIncident() + "\n");
          sb.append("Data início: ");
          sb.append(openTicket.getStartDate().format(dateFormat) + "\n");
          sb.append("Hora início: ");
          sb.append(openTicket.getStartTime().format(hourFormat) + "\n");

          if(isOpenTicketCompleted){
               sb.append(this.delimiterCharacter + "\n");
               sb.append("Data fim: ");
               sb.append(openTicket.getEndDate().format(dateFormat) + "\n");
               sb.append("Hora fim: ");
               sb.append(openTicket.getEndTime().format(hourFormat) + "\n\n");

               sb.append("Observações: ");
               sb.append(openTicket.getObservations());
          }

          return this.encode(sb.toString());
     }


     public String buildUrl(OpenTicket openTicket, Equipment opentTicketEquipment){
          String outlookDomainUrl = "https://outlook.office365.com/mail/deeplink/compose?";
          String emailSubject = this.buildEmailSubject(openTicket.getIdChamado());
          String emailBody = this.buildEmailBody(openTicket, opentTicketEquipment);
          StringBuilder url = new StringBuilder();

          String carbonCopyList = emailCarbonCopyAddressList.stream()
                  .map(String::trim)
                  .map(this::encode)
                  .collect(Collectors.joining(","));

          url.append(outlookDomainUrl);
          url.append("to=");
          url.append(this.encode(this.emailRecipientAddress));
          url.append("&cc=");
          url.append(carbonCopyList);
          url.append("&subject=");
          url.append(emailSubject);
          url.append("&body=");
          url.append(emailBody);

          return url.toString();
     }
}
