package com.example.Scam_detector.threats;

import com.example.Scam_detector.repository.ThreatDomainRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ThreatIntelService {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)\\b((?:https?://|www\\.)[^\\s<>\"']+|(?:[a-z0-9-]+\\.)+(?:com|in|org|net|xyz|top|click|ly|co|io|tk|info|online)(?:/[^\\s<>\"']*)?)");

    private static final Set<String> SHORTENERS = Set.of(
            "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "rb.gy", "is.gd", "ow.ly");

    private static final Set<String> RISKY_TLDS = Set.of(
            ".xyz", ".top", ".click", ".tk", ".online");

    private final ThreatDomainRepository threatDomainRepository;

    public record ThreatReport(
            boolean threatDbMatch,
            List<String> matchedDomains,
            List<String> heuristicSignals) {}

    public ThreatReport inspect(String content) {
        Set<String> matchedDomains = new LinkedHashSet<>();
        Set<String> signals = new LinkedHashSet<>();

        Matcher matcher = URL_PATTERN.matcher(content);
        while (matcher.find()) {
            String host = extractHost(matcher.group(1));
            if (host == null) continue;

            if (isBlocklisted(host)) {
                matchedDomains.add(host);
            }
            if (SHORTENERS.contains(host)) {
                signals.add("URL shortener detected: " + host);
            }
            if (host.matches("\\d+\\.\\d+\\.\\d+\\.\\d+")) {
                signals.add("Raw IP address URL detected: " + host);
            }
            RISKY_TLDS.stream()
                    .filter(host::endsWith)
                    .forEach(tld -> signals.add("High-risk TLD (" + tld + ") on host: " + host));
        }

        return new ThreatReport(
                !matchedDomains.isEmpty(),
                new ArrayList<>(matchedDomains),
                new ArrayList<>(signals));
    }

    private String extractHost(String rawUrl) {
        try {
            String withScheme = rawUrl.matches("(?i)^https?://.*") ? rawUrl : "https://" + rawUrl;
            String host = URI.create(withScheme).getHost();
            if (host == null) return null;
            host = host.toLowerCase();
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isBlocklisted(String host) {
        if (threatDomainRepository.existsByDomain(host)) return true;
        
        int dot = host.indexOf('.');
        while (dot > 0 && host.indexOf('.', dot + 1) > 0) {
            String parent = host.substring(dot + 1);
            if (threatDomainRepository.existsByDomain(parent)) return true;
            dot = host.indexOf('.', dot + 1);
        }
        return false;
    }
}