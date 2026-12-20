package com.service.implementation;

import com.config.preferences.AppPreferences;
import com.dto.appointment.AppointmentCreationDTO;
import com.dto.appointment.AppointmentInfoDTO;
import com.dto.appointment.AppointmentUpdateDTO;
import com.dto.appointment.PublicAppointmentDTO;
import com.dto.barberservice.BarberServiceInfoDTO;
import com.dto.client.ClientInfoDTO;
import com.dto.employee.EmployeeInfoDTO;
import com.dto.stats.*;
import com.enums.AppointmentStatus;
import com.exceptions.appointment.AppointmentNotFoundException;
import com.exceptions.barberservice.BarberServiceNotFoundException;
import com.exceptions.client.ClientNotFoundException;
import com.exceptions.common.EmployeeNotAvailableException;
import com.exceptions.employee.EmployeeNotFoundException;
import com.mapper.interfaces.AppointmentMapper;
import com.model.Appointment;
import com.model.BarberService;
import com.model.Client;
import com.model.Employee;
import com.repository.AppointmentRepository;
import com.repository.BarberServiceRepository;
import com.repository.ClientRepository;
import com.repository.EmployeeRepository;
import com.service.interfaces.AppointmentService;
import com.service.interfaces.BarberserviceService;
import com.service.interfaces.ClientService;
import com.service.interfaces.EmployeeService;
import com.validation.appointment.AppointmentValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.utils.time.TimeCalculation.*;
import static com.validation.employee.EmployeeServiceValidationHelper.validateEmployeeIsActive;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private static final String EMPLOYEE_SELECTOR_FIRST_ITEM = "Todos los empleados";
    private final ClientRepository clientRepository;
    private final BarberServiceRepository barberServiceRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentValidator validator;
    private final AppointmentMapper appointmentMapper;
    private final ClientService clientService;
    private final BarberserviceService barberserviceService;
    private final EmployeeService employeeService;
    private final AppPreferences appPreferences;

    @Override
    @Transactional
    public void registerNewAppointment(AppointmentCreationDTO dto) {

        validator.validateForCreation(dto);

        Client client = loadClient(dto.getClientID());
        BarberService service = loadBarberService(dto.getBarberserviceID());
        Employee employee = loadEmployee(dto.getEmployeeID());

        validateEmployeeIsActive(employee);

        checkEmployeeAvailabilityForCreation(employee, dto.getStartDateTime(), dto.getEndDateTime());

        Appointment newAppointment = appointmentMapper.mapAppointmentCreationDtoToEntity(dto, client, employee, service);

        appointmentRepository.save(newAppointment);
    }

    @Override
    @Transactional
    public void registerNewAppointment(PublicAppointmentDTO dto) {

        validator.validateForCreation(dto);

        BarberService service = loadBarberService(dto.getBarberServiceID());
        Employee employee = loadEmployee(dto.getEmployeeID());

        validateEmployeeIsActive(employee);

        LocalDateTime dateTime = LocalDateTime.of(dto.getDate(), dto.getStartTime());

        checkEmployeeAvailabilityForCreation(employee, dateTime, dateTime.plusMinutes(30));

        Appointment newAppointment = appointmentMapper.mapPublicAppointmentDTOtoEntity(dto, employee, service);

        appointmentRepository.save(newAppointment);
    }

    @Override
    @Transactional
    public void deleteAppointment(Long id) {

        Appointment appointmentOnDB = loadAppointment(id);

        appointmentRepository.delete(appointmentOnDB);
    }

    @Override
    public AppointmentInfoDTO getAppointmentInfo(Long id) {

        Appointment appointmentOnDB = loadAppointment(id);

        return appointmentMapper.mapEntityToInfoDto(appointmentOnDB);
    }

    @Override
    public List<AppointmentInfoDTO> getAppointmentsList() {

        return appointmentMapper.mapEntityToInfoDto(appointmentRepository.findAll());
    }

    @Override
    public List<AppointmentInfoDTO> liveSearch(String clientName, LocalDate date, AppointmentStatus selectedAppointmentStatus, String employeeName) {

        LocalDateTime startDateTime = null;
        LocalDateTime endDateTime = null;

        if (date != null) {

            startDateTime = date.atStartOfDay();
            endDateTime = date.atTime(LAST_SECOND_OF_DAY);
        }

        if (EMPLOYEE_SELECTOR_FIRST_ITEM.equals(employeeName)) employeeName = null;

        return appointmentMapper.mapEntityToInfoDto(appointmentRepository.liveSearchWithFilters(clientName, selectedAppointmentStatus, employeeName, startDateTime, endDateTime));
    }

    @Override
    public List<EmployeeInfoDTO> getEmployeesFromServiceInstance() {

        return employeeService.getEmployeeList();
    }

    @Override
    @Transactional
    public void markAppointmentAsComplete(AppointmentInfoDTO dto) {

        Appointment appointmentOnDB = loadAppointment(dto.getId());

        applyStatusChangeIfPresent(appointmentOnDB, AppointmentStatus.FINALIZADO, null, null);

        appointmentRepository.save(appointmentOnDB);
    }

    @Override
    @Transactional
    public void markAppointmentAsCanceled(AppointmentInfoDTO dto) {

        Appointment appointmentOnDB = loadAppointment(dto.getId());

        applyStatusChangeIfPresent(appointmentOnDB, AppointmentStatus.CANCELADO, null, null);

        appointmentRepository.save(appointmentOnDB);
    }

    @Override
    public List<BarberServiceInfoDTO> getBarberServicesFromServiceInstance() {

        return barberserviceService.getServicesList();
    }

    @Override
    public List<ClientInfoDTO> clientLiveSearchByName(String searchName) {

        return clientService.clientLiveSearchByName(searchName);
    }

    @Override
    public AppointmentTodayStatsDTO getAppointmentsTodayStats() {

        AppointmentTodayStatsDTO appointmentTodayStatsDTO = appointmentRepository.getAppointmentsTodayStats(getStartOfToday(), getEndOfToday());

        appointmentTodayStatsDTO = handleNullWithDefaultStats(
                appointmentTodayStatsDTO,
                () -> AppointmentTodayStatsDTO.builder().build()
        );

        if (appointmentTodayStatsDTO.getTotalAmountAsFinished() == null) {
            appointmentTodayStatsDTO.setTotalAmountAsFinished(0L);
        }
        if (appointmentTodayStatsDTO.getAppointmentCount() == null) {
            appointmentTodayStatsDTO.setAppointmentCount(0L);
        }

        return appointmentTodayStatsDTO;
    }

    @Override
    public AppointmentTomorrowStatsDTO getPendingAppointmentsStats() {

        AppointmentTomorrowStatsDTO appointmentTomorrowStatsDTO = appointmentRepository.getPendingAppointmentsStats(LocalDateTime.now());

        appointmentTomorrowStatsDTO = handleNullWithDefaultStats(
                appointmentTomorrowStatsDTO,
                () -> AppointmentTomorrowStatsDTO.builder().build()
        );

        if (appointmentTomorrowStatsDTO.getScheduledAppointmentsTomorrow() == null) {
            appointmentTomorrowStatsDTO.setScheduledAppointmentsTomorrow(0L);
        }
        if (appointmentTomorrowStatsDTO.getTotalPendingAppointments() == null) {
            appointmentTomorrowStatsDTO.setTotalPendingAppointments(0L);
        }

        return appointmentTomorrowStatsDTO;
    }

    @Override
    public AppointmentMonthlyComparisonDTO getMonthlyComparisonStats() {

        AppointmentMonthlyComparisonDTO comparisonStats = appointmentRepository.getMonthlyComparisonStats(
                getStartOfCurrentMonth().atStartOfDay(),
                getEndOfCurrentMonth().atTime(LAST_SECOND_OF_DAY),
                getStartOfCurrentMonth().minusMonths(1).atStartOfDay(),
                getEndOfCurrentMonth().minusMonths(1).atTime(LAST_SECOND_OF_DAY)
        );

        comparisonStats = handleNullWithDefaultStats(
                comparisonStats,
                () -> AppointmentMonthlyComparisonDTO.builder().build()
        );

        if (comparisonStats.getCurrentMonthAppointments() == null) {
            comparisonStats.setCurrentMonthAppointments(0L);
        }
        if (comparisonStats.getPreviousMonthAppointments() == null) {
            comparisonStats.setPreviousMonthAppointments(0L);
        }

        return comparisonStats;
    }

    @Override
    public AppointmentCanceledStatsDTO getCanceledStats() {

        Long canceledAppointmentsThisMonth = appointmentRepository.getAppointmentsMarkedAsCanceledDuringThisMonth(
                getStartOfCurrentMonth().atStartOfDay(),
                getEndOfCurrentMonth().atTime(LAST_SECOND_OF_DAY)
        );

        Long totalAppointmentsThisMonth = appointmentRepository.countByStartDateTimeBetween(
                getStartOfCurrentMonth().atStartOfDay(),
                getEndOfCurrentMonth().atTime(LAST_SECOND_OF_DAY)
        );

        AppointmentCanceledStatsDTO canceledStatsDTO = AppointmentCanceledStatsDTO.builder()
                .canceledAppointmentThisMonth(canceledAppointmentsThisMonth)
                .totalAppointmentsThisMonth(totalAppointmentsThisMonth)
                .build();

        canceledStatsDTO = handleNullWithDefaultStats(
                canceledStatsDTO,
                () -> AppointmentCanceledStatsDTO.builder().build()
        );

        Double cancelationPercentage = calculateCancellationPercentage(
                canceledStatsDTO.getCanceledAppointmentThisMonth(),
                canceledStatsDTO.getTotalAppointmentsThisMonth()
        );

        canceledStatsDTO.setCanceledAppointmentPercentage(cancelationPercentage);

        return canceledStatsDTO;
    }

    @Override
    public ExpectedIncomeStatDTO getExpectedIncomeToday() {

        Long appointmentsTodayCount = appointmentRepository.countByStartDateTimeBetween(getStartOfToday(), getEndOfToday());
        Double expectedIncomeByBarberServicePricesToday = appointmentRepository.getBarberServicePriceSumAcrossAppointments(getStartOfToday(), getEndOfToday());

        ExpectedIncomeStatDTO expectedIncomeStatDTO = ExpectedIncomeStatDTO.builder()
                .appointmentsToday(appointmentsTodayCount)
                .expectedIncomeSumForToday(expectedIncomeByBarberServicePricesToday)
                .build();

        double average = calculateAverageWithNullHandling(
                expectedIncomeByBarberServicePricesToday,
                appointmentsTodayCount == null || appointmentsTodayCount == 0 ? 0L : appointmentsTodayCount
        );

        expectedIncomeStatDTO.setAverageTicket(average);

        return expectedIncomeStatDTO;
    }

    @Override
    public Long getCount() {

        return appointmentRepository.count();
    }

    @Override
    public List<LocalTime> getAvailableSlots(LocalDate date, Long employeeId) {

        if (date.isBefore(getCurrentDate())) {

            return new ArrayList<>();
        }

        LocalTime openingTime = LocalTime.parse(appPreferences.getBarberShopOpeningTime());
        LocalTime closingTime = LocalTime.parse(appPreferences.getBarberShopClosingTime());

        LocalTime startTimeToSearch = openingTime;

        if (date.equals(getCurrentDate())) {

            LocalTime currentTime = getCurrentTime();

            if (!currentTime.isBefore(closingTime)) {

                return new ArrayList<>();
            }

            LocalTime nextSlot = currentTime.getMinute() <= 29
                    ? currentTime.withMinute(30)
                    : currentTime.plusHours(1).withMinute(0);

            nextSlot = nextSlot.withSecond(0).withNano(0);

            if (nextSlot.isAfter(openingTime)) startTimeToSearch = nextSlot;
        }

        List<LocalTime> availableSlots = new ArrayList<>();
        LocalTime currentSlot = startTimeToSearch;

        while (currentSlot.isBefore(closingTime)) {

            availableSlots.add(currentSlot);
            currentSlot = currentSlot.plusMinutes(30);
        }

        List<Appointment> bookedAppointments = appointmentRepository
                .getAppointmentsByEmployeeAndDate(employeeId, getStartOfGivenDate(date), getEndOfGivenDate(date))
                .stream()
                .filter(appointment -> appointment.getCurrentStatus() != AppointmentStatus.CANCELADO)
                .toList();

        List<LocalTime> occupiedTimes = bookedAppointments.stream()
                .map(appointment -> appointment.getStartDateTime().toLocalTime())
                .toList();

        availableSlots.removeAll(occupiedTimes);

        return availableSlots;
    }

    @Override
    @Transactional
    public void updateAppointment(Long id, AppointmentUpdateDTO dto) {

        validator.validateForUpdate(dto);

        Appointment appointmentToUpdate = loadAppointment(id);

        BarberService service = resolveIfBarberServiceWasModified(appointmentToUpdate, dto.getNewBarberserviceID());
        Employee employee = resolveIfEmployeeWasModified(appointmentToUpdate, dto.getNewEmployeeID());

        checkEmployeeAvailabilityForUpdate(employee, dto.getNewStartDateTime(), dto.getNewEndDateTime(), id);

        applyStatusChangeIfPresent(appointmentToUpdate, dto.getNewStatus(), dto.getNewStartDateTime(), dto.getNewEndDateTime());

        appointmentRepository.save(appointmentMapper.mapAppointmentUpdateDtoToEntity(dto, employee, service, appointmentToUpdate));
    }

    private Client loadClient(Long clientID) {

        if (clientID == null) return null;

        return clientRepository.findById(clientID).orElseThrow(ClientNotFoundException::new);
    }

    private BarberService loadBarberService(Long barberserviceID) {

        if (barberserviceID == null) return null;

        return barberServiceRepository.findById(barberserviceID).orElseThrow(BarberServiceNotFoundException::new);
    }

    private Employee loadEmployee(Long employeeID) {

        if (employeeID == null) return null;

        return employeeRepository.findById(employeeID).orElseThrow(EmployeeNotFoundException::new);
    }

    private Appointment loadAppointment(Long appointmentID) {

        if (appointmentID == null) return null;

        return appointmentRepository.findById(appointmentID).orElseThrow(AppointmentNotFoundException::new);
    }

    private double calculateAverageWithNullHandling(Double numerator, Long denominator) {

        if (denominator == null || denominator == 0) {

            return 0.0;
        }

        return numerator == null ? 0.0 : numerator / denominator;
    }

    private double calculateCancellationPercentage(Long canceled, Long total) {

        if (total == null || total == 0) {

            return 0.0;
        }

        return ((double) (canceled == null ? 0 : canceled) / total) * 100;
    }

    private void applyStatusChangeIfPresent(
            Appointment appointmentToUpdate,
            AppointmentStatus newStatus,
            LocalDateTime newStartDateTime,
            LocalDateTime newEndDateTime
    ) {

        if (newStatus != null) {

            appointmentToUpdate.changeStatus(newStatus);

        } else if (newStartDateTime != null || newEndDateTime != null) {

            appointmentToUpdate.changeStatus(AppointmentStatus.REPROGRAMADO);
        }
    }

    private void checkEmployeeAvailabilityForCreation(
            Employee employee,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime
    ) {

        checkEmployeeAvailability(employee, startDateTime, endDateTime, null);
    }

    private void checkEmployeeAvailabilityForUpdate(
            Employee employee,
            LocalDateTime newStartDateTime,
            LocalDateTime newEndDateTime,
            Long appointmentID) {
        checkEmployeeAvailability(employee, newStartDateTime, newEndDateTime, appointmentID
        );
    }

    private void checkEmployeeAvailability(
            Employee employee,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime,
            Long existingAppointmentId
    ) {

        boolean hasOverlap = existingAppointmentId == null
                ? appointmentRepository.existsOverlappingAppointmentOnCreate(employee.getEmployeeID(), startDateTime, endDateTime)
                : appointmentRepository.existsOverlappingAppointmentOnUpdate(employee.getEmployeeID(), startDateTime, endDateTime, existingAppointmentId);

        if (hasOverlap) {

            throw new EmployeeNotAvailableException();
        }
    }

    private Employee resolveIfEmployeeWasModified(Appointment appointmentToUpdate, Long newEmployeeID) {

        return resolveIfModified(
                appointmentToUpdate.getEmployee(),
                newEmployeeID,
                Employee::getEmployeeID,
                () -> loadEmployee(newEmployeeID)
        );
    }

    private BarberService resolveIfBarberServiceWasModified(Appointment appointmentToUpdate, Long newBarberserviceID) {

        return resolveIfModified(
                appointmentToUpdate.getBarberservice(),
                newBarberserviceID,
                BarberService::getBarbershopServiceID,
                () -> loadBarberService(newBarberserviceID)
        );
    }

    private <T> T resolveIfModified(T current, Long newId, Function<T, Long> idExtractor, Supplier<T> loader) {

        if (newId == null) {

            return current;
        }
        if (current != null && idExtractor.apply(current).equals(newId)) {

            return current;
        }
        return loader.get();
    }

    private <T> T handleNullWithDefaultStats(T statsDTO, Supplier<T> emptyFactory) {

        if (statsDTO != null) {

            return statsDTO;

        } else {

            return emptyFactory.get();
        }
    }
}
