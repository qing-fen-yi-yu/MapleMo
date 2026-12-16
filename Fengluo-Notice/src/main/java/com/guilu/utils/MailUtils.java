package com.guilu.utils;

import com.guilu.domain.po.ChannelConfig.MailConfig;
import jakarta.mail.*;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Properties;

public class MailUtils {
    public static boolean sendTest(MailConfig mailConfig){
        return send(mailConfig,"","",true);
    }
    public static boolean sendTest(String configJson,Class<? extends MailConfig> clazz){
        return send(configJson,clazz,"","",true);
    }
    public static boolean send(String configJson,Class<? extends MailConfig> clazz,String title,String content,boolean test){
        return send(JsonUtils.toBean(configJson,clazz),title,content,test);
    }
    public static boolean send(String configJson,Class<? extends MailConfig> clazz,String title,String content) {
        return send(JsonUtils.toBean(configJson,clazz),title,content);
    }
    public static boolean send(MailConfig mailConfig,String title,String content,boolean test){
        if(test){
            if(StringUtils.isBlank(content)){
                content = "<strong><font color=\"pink\">这是一条测试邮件</font></strong>" +
                        "<img src = \"https://ts2.tc.mm.bing.net/th/id/OIP-C.PNjHS059fhrl3ho7IPO1AQHaLu?r=0&rs=1&pid=ImgDetMain&o=7&rm=3\">";
            }
            if(StringUtils.isBlank(title)){
                title = "这是一封测试邮件";
            }
        }
        return send(mailConfig,title,content);
    }
    public static boolean send(MailConfig mailConfig,String title,String content) {
        String host = mailConfig.getHost();
        Integer port = mailConfig.getPort();

        String sendMail = mailConfig.getSendMail();
        String applyCode = mailConfig.getApplyCode();

        String recipients = mailConfig.getRecipients();
        long timeout = mailConfig.getTimeout();
        boolean tls = mailConfig.isTls();

        Properties properties = new Properties();
        properties.put("mail.transport.protocol", "smtp");
        properties.put("mail.smtp.host", host);
        if(timeout > 0L){
            properties.put("mail.smtp.timeout", String.valueOf(timeout));
        }
        properties.put("mail.smtp.port", String.valueOf(port));
        if (mailConfig.isSsl()) {
            properties.put("mail.smtp.ssl.enable", "true");
            properties.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            properties.put("mail.smtp.socketFactory.port", String.valueOf(port));
            properties.put("mail.smtp.socketFactory.fallback", "false");
        } else if(tls){
            properties.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
            properties.put("mail.smtp.starttls.enable", "true");
            properties.put("mail.smtp.starttls.required", "true");
        }
        Session session;

        if(StringUtils.isNotBlank(applyCode)){
            properties.put("mail.smtp.auth", "true");
            session = Session.getInstance(properties, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(sendMail, applyCode);
                }
            });
        } else {
            properties.put("mail.smtp.auth", "false");
            session = Session.getInstance(properties);
        }
        MimeMessage message = new MimeMessage(session);
        try {
            message.setContent(content,"text/html;charset=UTF-8");
            message.setSubject(title, StandardCharsets.UTF_8.name());
            message.setFrom(new InternetAddress(sendMail));
            message.setSentDate(new Date());

            setMessageRecipients(message,recipients,",");
            Transport.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }
        return true;
    }
    public static void setMessageRecipients(Message message,String recipients,String split) throws MessagingException {
        if (split == null || split.isBlank()) {
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipients));
            return;
        }
        message.setRecipients(Message.RecipientType.TO, getRecipientsAddress(recipients,split));
    }
    public static InternetAddress[] getRecipientsAddress(String recipients,String split) throws AddressException {
        String[] split1 = recipients.split(split);
        InternetAddress[] addresses = new InternetAddress[split1.length];
        for(int i = 0;i < split1.length;i++){
            addresses[i] = new InternetAddress(split1[i]);
        }
        return addresses;
    }

    public static boolean validMainConfig(String configJson){
        MailConfig mailConfig = JsonUtils.toBean(configJson, MailConfig.class);
        if(StringUtils.isBlank(mailConfig.getSendMail()) || StringUtils.isBlank(mailConfig.getHost()) ||
                StringUtils.isBlank(mailConfig.getRecipients())){
            return false;
        }
        return true;
    }
}
