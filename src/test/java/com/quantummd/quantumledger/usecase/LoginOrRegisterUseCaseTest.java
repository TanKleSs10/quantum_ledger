package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.LoginResult;
import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.LoginService;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.service.access.RegistrationAccessPolicy;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LoginOrRegisterUseCaseTest {
    private final LoginService loginService = mock(LoginService.class);
    private final AccountService accountService = mock(AccountService.class);
    private final RegistrationAccessPolicy registrationAccessPolicy = mock(RegistrationAccessPolicy.class);
    private final LoginOrRegisterUseCase useCase = new LoginOrRegisterUseCase(
            loginService,
            accountService,
            registrationAccessPolicy
    );

    @Test
    void registersAuthorizedIdentityWithValidDefaultProfileForMvp() {
        when(loginService.findIdentity(Channel.TELEGRAM, "123")).thenReturn(Optional.empty());
        when(registrationAccessPolicy.canAuthorize(Channel.TELEGRAM, "123")).thenReturn(true);
        when(loginService.saveUser(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });
        when(loginService.saveProfile(any(FinancialProfile.class))).thenAnswer(invocation -> {
            FinancialProfile profile = invocation.getArgument(0);
            profile.setId(2L);
            return profile;
        });
        when(loginService.saveIdentity(any(UserChannelIdentity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResult result = useCase.loginOrRegister(Channel.TELEGRAM, "123");

        ArgumentCaptor<FinancialProfile> profileCaptor = ArgumentCaptor.forClass(FinancialProfile.class);
        ArgumentCaptor<UserChannelIdentity> identityCaptor = ArgumentCaptor.forClass(UserChannelIdentity.class);
        verify(loginService).saveProfile(profileCaptor.capture());
        verify(loginService).saveIdentity(identityCaptor.capture());
        verify(accountService).ensureDefaultCashAccount(profileCaptor.getValue());

        FinancialProfile profile = profileCaptor.getValue();
        UserChannelIdentity identity = identityCaptor.getValue();

        assertThat(result.isNewUser()).isTrue();
        assertThat(result.authorizationStatus()).isEqualTo(AuthorizationStatus.AUTHORIZED);
        assertThat(profile.getName()).isEqualTo("Mis finanzas");
        assertThat(profile.getNormalizedName()).isEqualTo("mis finanzas");
        assertThat(profile.getPeriodStartDay()).isEqualTo(15);
        assertThat(identity.getActiveProfile()).isSameAs(profile);
        assertThat(identity.getAuthorizationStatus()).isEqualTo(AuthorizationStatus.AUTHORIZED);
        assertThat(identity.getAuthorizedAt()).isNotNull();
        assertThat(identity.getPendingAction()).isEqualTo(PendingAction.INITIAL_PROFILE_SETUP);
    }

    @Test
    void registersPendingIdentityWithoutCreatingFinancialDataWhenAccessIsDenied() {
        when(loginService.findIdentity(Channel.TELEGRAM, "123")).thenReturn(Optional.empty());
        when(loginService.saveUser(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });
        when(loginService.saveIdentity(any(UserChannelIdentity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResult result = useCase.loginOrRegister(Channel.TELEGRAM, "123");

        ArgumentCaptor<UserChannelIdentity> identityCaptor = ArgumentCaptor.forClass(UserChannelIdentity.class);
        verify(loginService).saveIdentity(identityCaptor.capture());
        UserChannelIdentity identity = identityCaptor.getValue();

        assertThat(result.authorizationStatus()).isEqualTo(AuthorizationStatus.PENDING);
        assertThat(identity.getAuthorizationStatus()).isEqualTo(AuthorizationStatus.PENDING);
        assertThat(identity.getAuthorizedAt()).isNull();
        assertThat(identity.getActiveProfile()).isNull();
        verify(loginService, never()).saveProfile(any());
        verifyNoInteractions(accountService);
    }

    @Test
    void promotesPendingIdentityWhenItIsAddedToAccessPolicy() {
        User user = user(1L);
        UserChannelIdentity identity = identity(user, null, AuthorizationStatus.PENDING);
        when(loginService.findIdentity(Channel.TELEGRAM, "123")).thenReturn(Optional.of(identity));
        when(registrationAccessPolicy.canAuthorize(Channel.TELEGRAM, "123")).thenReturn(true);
        when(loginService.findActiveProfiles(user)).thenReturn(List.of());
        when(loginService.saveProfile(any(FinancialProfile.class))).thenAnswer(invocation -> {
            FinancialProfile profile = invocation.getArgument(0);
            profile.setId(2L);
            return profile;
        });
        when(loginService.saveIdentity(identity)).thenReturn(identity);

        LoginResult result = useCase.loginOrRegister(Channel.TELEGRAM, "123");

        assertThat(result.authorizationStatus()).isEqualTo(AuthorizationStatus.AUTHORIZED);
        assertThat(result.isNewUser()).isFalse();
        assertThat(identity.getAuthorizationStatus()).isEqualTo(AuthorizationStatus.AUTHORIZED);
        assertThat(identity.getAuthorizedAt()).isNotNull();
        assertThat(identity.getActiveProfile()).isNotNull();
        verify(accountService).ensureDefaultCashAccount(identity.getActiveProfile());
    }

    @Test
    void returnsExistingAuthorizedIdentityWithOwnedActiveProfile() {
        User user = user(1L);
        FinancialProfile profile = profile(2L, user);
        UserChannelIdentity identity = identity(user, profile, AuthorizationStatus.AUTHORIZED);
        when(loginService.findIdentity(Channel.TELEGRAM, "123")).thenReturn(Optional.of(identity));
        when(loginService.findOwnedActiveProfile(2L, user)).thenReturn(Optional.of(profile));

        LoginResult result = useCase.loginOrRegister(Channel.TELEGRAM, "123");

        assertThat(result.isNewUser()).isFalse();
        assertThat(result.authorizationStatus()).isEqualTo(AuthorizationStatus.AUTHORIZED);
        verify(loginService, never()).saveIdentity(any());
        verify(loginService, never()).saveProfile(any());
        verify(accountService).ensureDefaultCashAccount(profile);
    }

    @Test
    void doesNotPrepareFinancialProfileForUnauthorizedIdentity() {
        User user = user(1L);
        UserChannelIdentity identity = identity(user, null, AuthorizationStatus.REVOKED);
        when(loginService.findIdentity(Channel.TELEGRAM, "123")).thenReturn(Optional.of(identity));

        LoginResult result = useCase.loginOrRegister(Channel.TELEGRAM, "123");

        assertThat(result.authorizationStatus()).isEqualTo(AuthorizationStatus.REVOKED);
        verify(loginService, never()).findActiveProfiles(any());
        verify(loginService, never()).saveIdentity(any());
        verify(loginService, never()).saveProfile(any());
        verifyNoInteractions(accountService);
    }

    @Test
    void replacesActiveProfileWhenItDoesNotBelongToIdentityUser() {
        User user = user(1L);
        FinancialProfile invalidProfile = profile(2L, new User());
        FinancialProfile ownedProfile = profile(3L, user);
        UserChannelIdentity identity = identity(user, invalidProfile, AuthorizationStatus.AUTHORIZED);
        when(loginService.findIdentity(Channel.TELEGRAM, "123")).thenReturn(Optional.of(identity));
        when(loginService.findOwnedActiveProfile(2L, user)).thenReturn(Optional.empty());
        when(loginService.findActiveProfiles(user)).thenReturn(List.of(ownedProfile));
        when(loginService.saveIdentity(identity)).thenReturn(identity);

        LoginResult result = useCase.loginOrRegister(Channel.TELEGRAM, "123");

        assertThat(result.authorizationStatus()).isEqualTo(AuthorizationStatus.AUTHORIZED);
        assertThat(identity.getActiveProfile()).isSameAs(ownedProfile);
        verify(loginService).saveIdentity(identity);
        verify(accountService).ensureDefaultCashAccount(ownedProfile);
    }

    private User user(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private FinancialProfile profile(Long id, User user) {
        FinancialProfile profile = new FinancialProfile();
        profile.setId(id);
        profile.setUser(user);
        profile.setName("Mis finanzas");
        profile.setPeriodStartDay(15);
        return profile;
    }

    private UserChannelIdentity identity(
            User user,
            FinancialProfile profile,
            AuthorizationStatus authorizationStatus
    ) {
        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setUser(user);
        identity.setActiveProfile(profile);
        identity.setChannel(Channel.TELEGRAM);
        identity.setExternalId("123");
        identity.setAuthorizationStatus(authorizationStatus);
        return identity;
    }
}
