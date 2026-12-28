package gov.fieldassist.service;

import gov.fieldassist.dto.LoginRequest;
import gov.fieldassist.dto.LoginResponse;
import gov.fieldassist.entity.User;
import gov.fieldassist.repository.UserRepository;
import gov.fieldassist.util.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // Static department code lookup -- mirrors the seeded `departments` table.
    // A DepartmentRepository could replace this; kept simple for hackathon scope.
    private static final String[] DEPT_CODES = {"", "ASHA", "AANGANWADI", "ADO", "ANM", "SURVEYOR", "PHC"};

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public Optional<LoginResponse> login(LoginRequest req) {
        Optional<User> userOpt = userRepository.findByUidAndIsActiveTrue(req.getUid());
        if (userOpt.isEmpty()) return Optional.empty();

        User user = userOpt.get();
        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            return Optional.empty();
        }

        String deptCode = user.getDepartmentId() < DEPT_CODES.length
                ? DEPT_CODES[user.getDepartmentId()] : "UNKNOWN";

        // Defence-in-depth: department picked at login must match the account's actual
        // department (Phase 9 -- never trust the client-submitted department alone).
        if (req.getDepartmentCode() != null && !req.getDepartmentCode().equalsIgnoreCase(deptCode)) {
            return Optional.empty();
        }

        String token = jwtUtil.generateToken(user.getUid(), user.getUserId(), deptCode, user.getJurisdictionId());
        return Optional.of(new LoginResponse(token, user.getFullName(), deptCode, user.getJurisdictionId()));
    }
}
