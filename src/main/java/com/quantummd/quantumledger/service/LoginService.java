package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.FinancialProfileRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class LoginService {
    private final UserRepository userRepository;
    private final FinancialProfileRepository financialProfileRepository;
    private final UserChannelIdentityRepository channelIdentityRepository;


    public LoginService(
            UserRepository userRepository,
            FinancialProfileRepository financialProfileRepository,
            UserChannelIdentityRepository channelIdentityRepository
    ) {
        this.userRepository = userRepository;
        this.financialProfileRepository = financialProfileRepository;
        this.channelIdentityRepository = channelIdentityRepository;
    }

    @Transactional
    public LoginResult loginOrRegister(Channel channel, String externalId) {
        System.out.println("[LoginService] loginOrRegister started: channel="
                + channel
                + ", externalId=" + externalId);
        Optional<UserChannelIdentity> existing = channelIdentityRepository.findByChannelAndExternalId(channel, externalId);

        if (existing.isPresent()) {
            UserChannelIdentity identity = existing.get();
            ensureActiveProfile(identity);
            System.out.println("[LoginService] existing user found: userId=" + identity.getUser().getId());
            return new LoginResult(identity.getUser(), false);
        }

        System.out.println("[LoginService] creating new user for channel identity");
        User newUser = new User();
        userRepository.save(newUser);
        System.out.println("[LoginService] new user saved: userId=" + newUser.getId());

        FinancialProfile defaultProfile = createDefaultProfile(newUser);

        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setUser(newUser);
        identity.setActiveProfile(defaultProfile);
        identity.setChannel(channel);
        identity.setExternalId(externalId);
        identity.setPendingAction(PendingAction.INITIAL_PROFILE_SETUP);
        channelIdentityRepository.save(identity);
        System.out.println("[LoginService] channel identity saved with pendingAction="
                + identity.getPendingAction());

        return new LoginResult(newUser, true);
    }

    private void ensureActiveProfile(UserChannelIdentity identity) {
        if (identity.getActiveProfile() != null) {
            return;
        }

        FinancialProfile defaultProfile = financialProfileRepository
                .findFirstByUserAndActiveTrueOrderByCreatedAtAsc(identity.getUser())
                .orElseGet(() -> createDefaultProfile(identity.getUser()));
        identity.setActiveProfile(defaultProfile);
        System.out.println("[LoginService] active financial profile assigned: profileId=" + defaultProfile.getId());
    }

    private FinancialProfile createDefaultProfile(User user) {
        FinancialProfile profile = new FinancialProfile();
        profile.setUser(user);
        profile.setMonthlyBudget(BigDecimal.ZERO);
        profile.setSavingsFloor(BigDecimal.ZERO);
        profile.setPeriodStartDay(15);

        FinancialProfile savedProfile = financialProfileRepository.save(profile);
        System.out.println("[LoginService] default financial profile saved: profileId=" + savedProfile.getId());
        return savedProfile;
    }
}
