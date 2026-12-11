package com.example.Scam_detector.threats;

import com.example.Scam_detector.repository.ThreatDomainRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThreatIntelServiceTest {

    @Mock
    private ThreatDomainRepository threatDomainRepository;

    @InjectMocks
    private ThreatIntelService threatIntelService;

    @Test
    void inspect_catchesBlocklistedParentDomainForSubdomain() {
        when(threatDomainRepository.existsByDomain("login.fake-sbi.xyz")).thenReturn(false);
        when(threatDomainRepository.existsByDomain("fake-sbi.xyz")).thenReturn(true);

        ThreatIntelService.ThreatReport report =
                threatIntelService.inspect("Click https://login.fake-sbi.xyz/kyc now!");

        assertTrue(report.threatDbMatch());
        assertTrue(report.matchedDomains().contains("login.fake-sbi.xyz"));
    }

    @Test
    void inspect_flagsUrlShortenerWithoutBlocklistMatch() {
        when(threatDomainRepository.existsByDomain("bit.ly")).thenReturn(false);

        ThreatIntelService.ThreatReport report =
                threatIntelService.inspect("Verify account at bit.ly/verify-now");

        assertFalse(report.threatDbMatch());
        assertTrue(report.heuristicSignals().stream().anyMatch(s -> s.contains("shortener")));
    }

    @Test
    void inspect_cleanOfficialMessageHasNoThreatSignals() {
        when(threatDomainRepository.existsByDomain("sbi.co.in")).thenReturn(false);

        ThreatIntelService.ThreatReport report =
                threatIntelService.inspect("Visit https://www.sbi.co.in for official info.");

        assertFalse(report.threatDbMatch());
        assertTrue(report.heuristicSignals().isEmpty());
    }
}