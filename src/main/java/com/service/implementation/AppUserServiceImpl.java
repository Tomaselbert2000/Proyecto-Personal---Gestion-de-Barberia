package com.service.implementation;

import com.dto.appuser.AppUserCreationDTO;
import com.dto.appuser.AppUserInfoDTO;
import com.dto.appuser.AppUserUpdateDTO;
import com.dto.credentials.CredentialsUpdateDTO;
import com.exceptions.appuser.AppUserNotFoundException;
import com.exceptions.appuser.UsernameTakenException;
import com.mapper.interfaces.AppUserMapper;
import com.model.AppUser;
import com.repository.AppUserRepository;
import com.service.interfaces.AppUserService;
import com.validation.app_user.AppUserValidator;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.BooleanSupplier;

@Service
@RequiredArgsConstructor
public class AppUserServiceImpl implements AppUserService, UserDetailsService {

    private final AppUserRepository appUserRepository;
    private final AppUserMapper appUserMapper;
    private final AppUserValidator validator;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void createAppUser(AppUserCreationDTO appUserCreationDTO) {

        validator.validateDTO(appUserCreationDTO);

        checkUsernameAvailability(appUserCreationDTO.getUsername(),
                () -> appUserRepository.existsByUsername(appUserCreationDTO.getUsername()));

        AppUser newUser = appUserMapper.mapAppUserCreationDTOtoEntity(appUserCreationDTO);

        newUser.setPassword(encodePassword(newUser.getPassword()));

        appUserRepository.save(newUser);
    }

    @Override
    @Transactional
    public void deleteAppUser(Long appUserId) {

        AppUser existingAppUser = loadAppUser(appUserId);

        appUserRepository.delete(existingAppUser);
    }

    @Override
    public AppUserInfoDTO getAppUserById(Long appUserId) {

        AppUser existingAppUser = loadAppUser(appUserId);

        return appUserMapper.mapAppUserToInfoDTO(existingAppUser);
    }

    @Override
    @Transactional
    public void updateAppUser(Long appUserId, AppUserUpdateDTO updateDTO) {

        AppUser existingAppUser = loadAppUser(appUserId);

        validator.validateDTO(updateDTO);

        checkUsernameAvailability(updateDTO.getUsername(),
                () -> appUserRepository.existsByUsernameAndUserIdNot(updateDTO.getUsername(), existingAppUser.getUserId()));

        appUserMapper.mapAppUserUpdateDTOtoEntity(updateDTO, existingAppUser);

        checkIfPasswordChangedAndEncryptIt(updateDTO, existingAppUser);

        appUserRepository.save(existingAppUser);
    }

    @Override
    @Transactional
    public void updateCredentials(String currentUsername, CredentialsUpdateDTO credentialsUpdateDTO) {

        AppUser existingAppUser = loadAppUserByUsername(currentUsername);

        existingAppUser.setPassword(encodePassword(credentialsUpdateDTO.getPassword()));

        appUserRepository.save(existingAppUser);
    }

    @Override
    public Boolean signIn(String username, String password) {

        AppUser existingAppUser = loadAppUserByUsername(username);

        return passwordEncoder.matches(password, existingAppUser.getPassword());
    }

    private AppUser loadAppUser(Long appUserId) {

        return appUserRepository.findById(appUserId).orElseThrow(AppUserNotFoundException::new);
    }

    private AppUser loadAppUserByUsername(String username) {

        return appUserRepository.findByUsername(username).orElseThrow(AppUserNotFoundException::new);
    }

    private void checkUsernameAvailability(String username, BooleanSupplier usernameAlreadyTaken) {

        if (username != null) {

            if (usernameAlreadyTaken.getAsBoolean()) throw new UsernameTakenException();
        }
    }

    private String encodePassword(String password) {

        if (password != null) {

            return passwordEncoder.encode(password);
        }

        return "";
    }

    private void checkIfPasswordChangedAndEncryptIt(AppUserUpdateDTO updateDTO, AppUser existingAppUser) {

        if (updateDTO.getPassword() != null && !updateDTO.getPassword().isEmpty()) {

            existingAppUser.setPassword(encodePassword(updateDTO.getPassword()));
        }
    }

    @Override
    public @NonNull UserDetails loadUserByUsername(@NonNull String username) throws UsernameNotFoundException {

        AppUser existingAppUser = appUserRepository.findByUsername(username).orElseThrow(() -> new UsernameNotFoundException(username));

        return User.builder()
                .username(existingAppUser.getUsername())
                .password(existingAppUser.getPassword())
                .roles(existingAppUser.getHasAdminRights() ? "ADMIN" : "USER")
                .build();
    }
}
