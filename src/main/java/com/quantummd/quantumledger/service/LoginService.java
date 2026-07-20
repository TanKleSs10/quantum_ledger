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

    @Transactional(readOnly = true)
    public Optional<UserChannelIdentity> findIdentity(Channel channel, String externalId) {
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId);
    }

    @Transactional
    public User createUser() {
        System.out.println("[LoginService] creating new user");
        User newUser = new User();
        User savedUser = userRepository.save(newUser);
        System.out.println("[LoginService] new user saved: userId=" + savedUser.getId());
        return savedUser;
    }

    @Transactional
    public UserChannelIdentity createIdentity(
            User user,
            FinancialProfile activeProfile,
            Channel channel,
            String externalId,
            PendingAction pendingAction
    ) {
        System.out.println("[LoginService] creating channel identity: userId="
                + user.getId()
                + ", channel=" + channel
                + ", externalId=" + externalId);
        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setUser(user);
        identity.setActiveProfile(activeProfile);
        identity.setChannel(channel);
        identity.setExternalId(externalId);
        identity.setPendingAction(pendingAction);
        UserChannelIdentity savedIdentity = channelIdentityRepository.save(identity);
        System.out.println("[LoginService] channel identity saved with pendingAction="
                + savedIdentity.getPendingAction());
        return savedIdentity;
    }

    @Transactional
    public void assignActiveProfile(UserChannelIdentity identity, FinancialProfile profile) {
        identity.setActiveProfile(profile);
        System.out.println("[LoginService] active financial profile assigned: profileId=" + profile.getId());
    }

    @Transactional(readOnly = true)
    public Optional<FinancialProfile> findFirstActiveProfile(User user) {
        return financialProfileRepository.findFirstByUserAndActiveTrueOrderByCreatedAtAsc(user);
    }

    @Transactional
    public FinancialProfile createDefaultProfile(User user) {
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
