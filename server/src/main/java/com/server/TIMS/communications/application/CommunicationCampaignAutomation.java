package com.server.TIMS.communications.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CommunicationCampaignAutomation {
    private final CommunicationCampaignService campaigns;

    public CommunicationCampaignAutomation(CommunicationCampaignService campaigns) {
        this.campaigns = campaigns;
    }

    @Scheduled(fixedDelayString = "${app.communications.campaign-poll-interval-ms:30000}")
    public void dispatchDueCampaigns() {
        campaigns.dispatchDueCampaigns();
    }
}
