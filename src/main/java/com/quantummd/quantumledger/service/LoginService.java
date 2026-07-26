package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.FinancialProfileRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
        return channelIdentityRepository.findWithUserAndActiveProfileByChannelAndExternalId(channel, externalId);
    }

    @Transactional
    public User saveUser(User user) {
        System.out.println("[LoginService] saving user");
        User savedUser = userRepository.save(user);
        System.out.println("[LoginService] new user saved: userId=" + savedUser.getId());
        return savedUser;
    }

    @Transactional
    public UserChannelIdentity saveIdentity(UserChannelIdentity identity) {
        System.out.println("[LoginService] saving channel identity: userId="
                + identity.getUser().getId()
                + ", channel=" + identity.getChannel()
                + ", externalId=" + identity.getExternalId());
        UserChannelIdentity savedIdentity = channelIdentityRepository.save(identity);
        System.out.println("[LoginService] channel identity saved: authorizationStatus="
                + savedIdentity.getAuthorizationStatus());
        return savedIdentity;
    }

    @Transactional
    public FinancialProfile saveProfile(FinancialProfile profile) {
        FinancialProfile savedProfile = financialProfileRepository.save(profile);
        System.out.println("[LoginService] financial profile saved: profileId=" + savedProfile.getId());
        return savedProfile;
    }

    @Transactional(readOnly = true)
    public Optional<FinancialProfile> findOwnedActiveProfile(Long profileId, User user) {
        return financialProfileRepository.findByIdAndUserAndActiveTrue(profileId, user);
    }

    @Transactional(readOnly = true)
    public List<FinancialProfile> findActiveProfiles(User user) {
        return financialProfileRepository.findByUserAndActiveTrueOrderByNameAsc(user);
    }
}
