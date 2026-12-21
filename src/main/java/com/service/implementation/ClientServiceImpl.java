package com.service.implementation;

import com.dto.client.ClientCreationDTO;
import com.dto.client.ClientInfoDTO;
import com.dto.client.ClientUpdateDTO;
import com.dto.stats.*;
import com.enums.ClientNotesFilter;
import com.enums.RegisteredPhoneFilter;
import com.enums.RegistrationDateRange;
import com.exceptions.client.ClientNotFoundException;
import com.exceptions.client.DuplicatedEmailException;
import com.exceptions.client.DuplicatedNationalIDCardNumberException;
import com.exceptions.client.DuplicatedPhoneNumberException;
import com.mapper.interfaces.ClientMapper;
import com.model.Client;
import com.repository.ClientRepository;
import com.service.interfaces.ClientService;
import com.validation.client.ClientValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.dto.stats.EmptyStatDTOFactory.*;
import static com.utils.time.TimeCalculation.getCurrentDate;
import static com.utils.time.TimeCalculation.getEndOfCurrentMonth;

@Service
@RequiredArgsConstructor
public class ClientServiceImpl implements ClientService {

    private final ClientMapper mapper;

    private final ClientRepository clientRepository;

    private final ClientValidator validator;

    @Override
    @Transactional
    public void registerNewClient(ClientCreationDTO dto) {

        validator.validateDTO(dto);

        checkNationalIDCardNumberAvailability(dto.getNationalIdentityCardNumber());

        checkEmailAvailability(() -> clientRepository.existsByEmail(dto.getEmail()));

        checkPhoneNumberListAvailability(
                () -> clientRepository.existsByAnyPhoneNumberInList(dto.getPhoneNumbersList()));

        LocalDate registrationDate = getCurrentDate();

        clientRepository.save(mapper.mapClientCreationDTOtoEntity(dto, registrationDate));
    }

    @Override
    @Transactional
    public void deleteClient(String nicn) {

        Client client = loadClient(nicn);

        clientRepository.delete(client);
    }

    @Override
    @Transactional
    public void deleteClient(Long id) {

        Client client = loadClient(id);

        clientRepository.delete(client);
    }

    @Override
    @Transactional
    public void updateClient(String nicn, ClientUpdateDTO dto) {

        applyClientUpdate(loadClient(nicn), dto);
    }

    @Override
    @Transactional
    public void updateClient(Long clientID, ClientUpdateDTO dto) {

        applyClientUpdate(loadClient(clientID), dto);
    }

    @Override
    public ClientInfoDTO getClientInfo(String nicn) {

        Client client = loadClient(nicn);

        return mapper.mapClientToInfoDTO(client);
    }

    @Override
    public ClientInfoDTO getClientInfo(Long id) {

        Client client = loadClient(id);

        return mapper.mapClientToInfoDTO(client);
    }

    @Override
    public List<ClientInfoDTO> clientLiveSearchByName(String name) {

        return mapper.mapClientToInfoDTO(clientRepository.clientLiveSearchByName(name));
    }

    @Override
    public ClientAcquisitionStatsDTO getClientStatsVsLastMonth() {

        Long clientsRegisteredDuringThisMonth = clientRepository.getClientCountByRegistrationDateRange(
                resolveRegistrationDateLimit(RegistrationDateRange.ESTE_MES),
                getEndOfCurrentMonth());

        LocalDate date = resolveRegistrationDateLimit(RegistrationDateRange.ESTE_MES);

        assert date != null;

        Long clientsRegisteredTheLastMonth = clientRepository.getClientCountByRegistrationDateRange(
                date.minusMonths(1),
                getEndOfCurrentMonth().minusMonths(1)
        );

        return ClientAcquisitionStatsDTO.builder()
                .newClientsThisMonth(clientsRegisteredDuringThisMonth)
                .newClientsLastMonth(clientsRegisteredTheLastMonth)
                .percentageVsLastMonth(calculatePercentage(clientsRegisteredDuringThisMonth, clientsRegisteredTheLastMonth))
                .build();
    }

    @Override
    public List<ClientInfoDTO> liveSearch(
            String clientName,
            RegistrationDateRange registrationDateRange,
            RegisteredPhoneFilter phoneFilter,
            ClientNotesFilter notesFilter
    ) {

        LocalDate registrationDateLimit = resolveRegistrationDateLimit(registrationDateRange);

        List<Client> clients = clientRepository.liveSearch(clientName, registrationDateLimit, resolveHasPhoneFilter(phoneFilter), resolveHasNotesFilter(notesFilter));

        return mapper.mapClientToInfoDTO(clients);
    }

    @Override
    public List<ClientInfoDTO> getClientList() {

        List<Client> clients = clientRepository.findAll();

        return mapper.mapClientToInfoDTO(clients);
    }

    @Override
    public TotalClientsStatsDTO getTotalClientsStats() {

        TotalClientsStatsDTO totalClientsStatsDTO = clientRepository.getTotalClientsStats(
                resolveRegistrationDateLimit(RegistrationDateRange.ESTE_MES),
                getEndOfCurrentMonth());

        if (totalClientsStatsDTO.getTotalClientsCount() == null || totalClientsStatsDTO.getClientsRegisteredThisMonth() == null)
            return emptyTotalClientsStatsDTO();

        return totalClientsStatsDTO;
    }

    @Override
    public ClientPhoneNumberStatsDTO getPhoneNumberRegistrationStats() {

        ClientPhoneNumberStatsDTO clientPhoneNumberStatsDTO = clientRepository.getPhoneNumberRegistrationStats();

        if (clientPhoneNumberStatsDTO == null || clientPhoneNumberStatsDTO.getClientsWithAtLeastOnePhoneNumber() == null)
            return emptyClientPhoneNumberStatsDTO();

        return clientPhoneNumberStatsDTO;
    }

    @Override
    public ClientRegistrationTrendStatDTO getClientRegistrationTrendStats() {

        LocalDate date = resolveRegistrationDateLimit(RegistrationDateRange.ESTE_MES);

        assert date != null;

        ClientRegistrationTrendStatDTO clientRegistrationTrendStatDTO = clientRepository.getClientRegistrationTrend(
                resolveRegistrationDateLimit(RegistrationDateRange.ESTE_MES),
                getEndOfCurrentMonth(),
                date.minusMonths(1),
                getEndOfCurrentMonth().minusMonths(1)
        );

        if (clientRegistrationTrendStatDTO == null || clientRegistrationTrendStatDTO.getClientsRegisteredDuringThisMonth() == null)
            return emptyClientRegistrationTrendStatDTO();

        Long clientsThisMonth = clientRegistrationTrendStatDTO.getClientsRegisteredDuringThisMonth();
        Long clientsLastMonth = clientRegistrationTrendStatDTO.getClientsRegisteredDuringTheLastMonth();

        clientRegistrationTrendStatDTO.setTrendPercentage(calculatePercentage(clientsThisMonth, clientsLastMonth));

        return clientRegistrationTrendStatDTO;
    }

    @Override
    public ClientNotesStatsDTO getClientNotesStats() {

        ClientNotesStatsDTO clientNotesStatsDTO = clientRepository.getClientsNotesStats();

        if (clientNotesStatsDTO == null || clientNotesStatsDTO.getClientsWithNotes() == null)
            return emptyClientNotesStatsDTO();

        Long notesCount = clientNotesStatsDTO.getClientsWithNotes();
        Long noNotesCount = clientNotesStatsDTO.getClientsWithoutNotes();
        long totalCount = notesCount + noNotesCount;

        clientNotesStatsDTO.setClientsWithNotesPercentage(
                totalCount != 0L ? ((double) notesCount / totalCount) * 100 : 0.0);

        return clientNotesStatsDTO;
    }

    private Client loadClient(String nationalIdentityCardNumber) {

        return clientRepository.findByNationalIdentityCardNumber(nationalIdentityCardNumber).orElseThrow(ClientNotFoundException::new);
    }

    private Client loadClient(Long clientID) {

        return clientRepository.findById(clientID).orElseThrow(ClientNotFoundException::new);
    }

    private LocalDate resolveRegistrationDateLimit(RegistrationDateRange registrationDateRange) {

        return switch (registrationDateRange == null ? RegistrationDateRange.TODOS : registrationDateRange) {
            case TODOS -> null;
            case ULTIMOS_30_DIAS -> getCurrentDate().minusDays(30);
            case ESTE_MES -> getCurrentDate().withDayOfMonth(1);
            case ESTE_AÑO -> getCurrentDate().withDayOfYear(1);
        };
    }

    private Boolean resolveHasPhoneFilter(RegisteredPhoneFilter phoneFilter) {

        return switch (phoneFilter == null ? RegisteredPhoneFilter.TODOS : phoneFilter) {
            case TODOS -> null;
            case CON_TELEFONO_REGISTRADO -> true;
            case SIN_TELEFONO_REGISTRADO -> false;
        };
    }

    private Boolean resolveHasNotesFilter(ClientNotesFilter notesFilter) {

        return switch (notesFilter == null ? ClientNotesFilter.TODOS : notesFilter) {
            case TODOS -> null;
            case CON_OBSERVACIONES -> true;
            case SIN_OBSERVACIONES -> false;
        };
    }

    private void applyClientUpdate(Client client, ClientUpdateDTO dto) {

        validator.validateDTO(dto);

        checkNationalIDCardNumberAvailability(client.getClientID(), dto.getNationalIdentityCardNumber());

        checkEmailAvailability(
                () -> clientRepository.existsByEmailAndClientIDNot(dto.getEmail(), client.getClientID()));

        checkPhoneNumberListAvailability(
                () -> clientRepository.existsByAnyPhoneNumberInListAndClientIDNot(dto.getPhoneNumbersList(), client.getClientID()));

        clientRepository.save(mapper.mapClientUpdateDTOtoEntity(client, dto));
    }

    private void checkNationalIDCardNumberAvailability(String nationalIdentityCardNumber) {

        if (clientRepository.existsByNationalIdentityCardNumber(nationalIdentityCardNumber))
            throw new DuplicatedNationalIDCardNumberException();
    }

    private void checkNationalIDCardNumberAvailability(Long clientID, String nationalIdentityCardNumber) {

        if (clientRepository.existsByNationalIdentityCardNumberAndClientIDNot(nationalIdentityCardNumber, clientID))
            throw new DuplicatedNationalIDCardNumberException();
    }

    private void checkEmailAvailability(BooleanSupplier emailAlreadyRegistered) {

        if (emailAlreadyRegistered.getAsBoolean()) throw new DuplicatedEmailException();
    }

    private void checkPhoneNumberListAvailability(BooleanSupplier anyPhoneNumberRegistered) {

        if (anyPhoneNumberRegistered.getAsBoolean()) throw new DuplicatedPhoneNumberException();
    }

    private double calculatePercentage(long numerator, long denominator) {

        if (denominator == 0L) return 0.0;

        return ((double) (numerator - denominator) / denominator) * 100;
    }
}