package com.forwardos.orchestrator.email;

import com.forwardos.orchestrator.orchestrator.DocumentProcessingStateRepository;
import com.forwardos.orchestrator.orchestrator.DocumentStateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.search.FlagTerm;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EmailIngestionService {
    private static final Logger log = LoggerFactory.getLogger(EmailIngestionService.class);

    private final EmailInboxRepository inboxRepo;
    private final EmailIngestionLogRepository logRepo;
    private final DocumentProcessingStateRepository docRepo;
    private final DocumentStateService documentStateService;

    // heuristic: look for UUID in subject/body
    private static final Pattern UUID_PATTERN = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public EmailIngestionService(EmailInboxRepository inboxRepo,
                                 EmailIngestionLogRepository logRepo,
                                 DocumentProcessingStateRepository docRepo,
                                 DocumentStateService documentStateService) {
        this.inboxRepo = inboxRepo;
        this.logRepo = logRepo;
        this.docRepo = docRepo;
        this.documentStateService = documentStateService;
    }

    // Poll every minute in this demo; in prod increase interval
    @Scheduled(fixedDelayString = "${email.poll.delay:60000}")
    public void scheduledPoll() {
        try {
            pollAllActiveInboxes();
        } catch (Exception e) {
            log.error("Error during scheduled email poll", e);
        }
    }

    public void pollAllActiveInboxes() {
        List<EmailInbox> inboxes = inboxRepo.findAll();
        for (EmailInbox inbox : inboxes) {
            if (Boolean.FALSE.equals(inbox.getIsActive())) continue;
            try { pollInbox(inbox); } catch (Exception e) { log.warn("Failed polling {}", inbox.getName(), e); }
        }
    }

    @Transactional
    public void pollInbox(EmailInbox inbox) throws Exception {
        Properties props = new Properties();
        String protocol = "imap";
        props.put("mail.store.protocol", protocol);
        props.put("mail.imap.ssl.enable", inbox.getUseSsl().toString());

        Session session = Session.getInstance(props);
        Store store = session.getStore(protocol);
        try {
            // NOTE: credentials may be null for read-only anonymous access depending on server
            store.connect(inbox.getHost(), inbox.getPort(), inbox.getUsername(), null);
        } catch (AuthenticationFailedException afe) {
            // try without username/password
            store.connect(inbox.getHost(), inbox.getPort(), null, null);
        }

        Folder folder = store.getFolder(inbox.getFolder());
        folder.open(Folder.READ_ONLY);

        Message[] messages = folder.getMessages();
        log.info("{}: found {} messages", inbox.getName(), messages.length);

        for (Message m : messages) {
            try {
                String[] mids = m.getHeader("Message-ID");
                String mid = (mids != null && mids.length>0) ? mids[0] : null;
                if (mid == null) {
                    // create synthetic id from subject+date
                    mid = "SYNTH:" + Objects.toString(m.getSubject(), "") + ":" + m.getReceivedDate();
                }

                if (logRepo.findByMessageId(mid).isPresent()) continue; // already processed

                EmailIngestionLog rec = new EmailIngestionLog();
                rec.setMessageId(mid);
                rec.setTenantId(inbox.getTenantId());
                rec.setSubject(m.getSubject());
                Address[] from = m.getFrom();
                if (from != null && from.length>0) rec.setFromAddress(((InternetAddress)from[0]).getAddress());
                if (m.getReceivedDate()!=null) rec.setReceivedAt(OffsetDateTime.ofInstant(m.getReceivedDate().toInstant(), ZoneOffset.UTC));
                rec.setStatus("RECEIVED");

                // read body text
                String body = extractTextFromMessage(m);
                rec.setRawBody(body);

                // store headers
                StringBuilder headers = new StringBuilder();
                Enumeration<?> hdrs = m.getAllHeaders();
                while (hdrs.hasMoreElements()){
                    Header h = (Header) hdrs.nextElement();
                    headers.append(h.getName()).append(": ").append(h.getValue()).append('\n');
                }
                rec.setRawHeaders(headers.toString());

                // attempt to associate to document via UUID heuristics
                Matcher mm = UUID_PATTERN.matcher(body != null ? body : (m.getSubject() != null ? m.getSubject() : ""));
                if (mm.find()) {
                    try { rec.setDocumentId(UUID.fromString(mm.group())); } catch(Exception ex) {}
                }

                logRepo.save(rec);

                // if associated, optionally advance document or add note
                if (rec.getDocumentId()!=null) {
                    try {
                        documentStateService.recordFailure(rec.getTenantId(), rec.getDocumentId(), "Inbound email linked: " + rec.getSubject());
                    } catch (Exception e){ log.debug("Non-fatal when recording linked email note", e); }
                }

                rec.setProcessedAt(OffsetDateTime.now());
                rec.setStatus("PROCESSED");
                logRepo.save(rec);

            } catch (Exception ex) {
                log.warn("Error processing message", ex);
            }
        }

        folder.close(false);
        store.close();

        inbox.setLastChecked(OffsetDateTime.now());
        inboxRepo.save(inbox);
    }

    private String extractTextFromMessage(Message message) {
        try {
            Object content = message.getContent();
            if (content instanceof String) return (String) content;
            if (content instanceof Multipart) {
                Multipart mp = (Multipart) content;
                for (int i=0;i<mp.getCount();i++){
                    BodyPart bp = mp.getBodyPart(i);
                    Object partCont = bp.getContent();
                    if (partCont instanceof String) return (String) partCont;
                }
            }
            return null;
        } catch (Exception e) {
            log.debug("Failed to extract text from message", e);
            return null;
        }
    }
}
