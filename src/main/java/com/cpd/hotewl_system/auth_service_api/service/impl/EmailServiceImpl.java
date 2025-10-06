package com.cpd.hotewl_system.auth_service_api.service.impl;

import com.cpd.hotewl_system.auth_service_api.service.EmailService;
import com.cpd.hotewl_system.auth_service_api.util.EmailTemplateHelper;
import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final EmailTemplateHelper emailTemplateHelper;
    @Value("${fromEmail}")
    private String senderEmail;
    @Value("${emailKey}")
    private String apiKey;



    @Override
    public boolean sendUserSignUpVerificationCode(String toEmail, String subject, String otp, String firstname) {
        String htmlBody = emailTemplateHelper.loadHtmlTemplate("templates/otpVerification.html");
//        htmlBody = htmlBody.replace("${firstname}",firstname);
//        htmlBody = htmlBody.replace("${otp}",otp);
//        htmlBody = htmlBody.replace("${year}",String.valueOf(Year.now().getValue()));

        Email from = new Email(senderEmail);
        Email to = new Email(toEmail);
        Content content = new Content("text/html",htmlBody);
        Mail mail = new Mail(from,subject,to,content);
        SendGrid sg = new SendGrid(apiKey);
        Request request = new Request();

        try{
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());
            Response response = sg.api(request);
        } catch (IOException e) {
            System.out.println(e);
            throw new RuntimeException(e);
        }
        return true;
    }

    @Override
    public boolean sendHostPassword(String toEmail, String subject, String password, String firstname) throws IOException {
        String htmlBody = emailTemplateHelper.loadHtmlTemplate("templates/hostInit.html");
//        htmlBody = htmlBody.replace("${firstname}",firstname);
//        htmlBody = htmlBody.replace("${password}",password);
//        htmlBody = htmlBody.replace("${year}",String.valueOf(Year.now().getValue()));

        Email from = new Email(senderEmail);
        Email to = new Email(toEmail);
        Content content = new Content("text/html",htmlBody);
        Mail mail = new Mail(from,subject,to,content);
        SendGrid sg = new SendGrid(apiKey);
        Request request = new Request();

        try{
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());
            Response response = sg.api(request);
        } catch (IOException e) {
            System.out.println(e);
            throw new RuntimeException(e);
        }
        return true;
    }
}
