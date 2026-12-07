package com.vaultpulse.payops.controller;

import com.vaultpulse.payops.model.*;
import com.vaultpulse.payops.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/pg")
public class PgOpsController {

    @Value("${OWNER_PASSKEY:changeme}")
    private String OWNER_SECRET;

    @Autowired
    private PgUnitRepository unitRepository;

    @Autowired
    private PgMessageRepository messageRepository;

    @Autowired
    private PgResidentAccessRepository residentRepository;

    @Autowired
    private PgAnnouncementRepository announcementRepository;

    @PostMapping("/auth/owner-login")
    public ResponseEntity<?> ownerLogin(@RequestBody Map<String, String> body) {
        String pass = body != null ? body.get("password") : null;
        String email = (body != null && body.get("email") != null && !body.get("email").isBlank())
                ? body.get("email").trim().toLowerCase()
                : "owner@vaultpulse.in";
        String name = (body != null && body.get("name") != null && !body.get("name").isBlank())
                ? body.get("name").trim()
                : "Building Owner";

        if (!OWNER_SECRET.equals(pass)) {
            Map<String, Object> err = new HashMap<String, Object>();
            err.put("authorized", false);
            err.put("message", "Invalid Owner Passkey. Only authorized owner with valid password can enter.");
            return ResponseEntity.status(401).body(err);
        }

        Map<String, Object> res = new HashMap<String, Object>();
        res.put("authorized", true);
        res.put("role", "ADMIN");
        res.put("name", name);
        res.put("email", email);
        res.put("roomNumber", "Owner-HQ");
        res.put("bedCode", "Tower-Control");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/auth/customer-login")
    public ResponseEntity<?> customerLogin(@RequestBody Map<String, String> body) {
        String email = body != null && body.get("email") != null ? body.get("email").trim().toLowerCase() : "";
        if (email.isBlank()) {
            Map<String, Object> err = new HashMap<String, Object>();
            err.put("authorized", false);
            err.put("message", "Email is required for resident login.");
            return ResponseEntity.status(400).body(err);
        }

        Optional<PgResidentAccess> residentOpt = residentRepository.findByEmailIgnoreCase(email);
        if (residentOpt.isEmpty() || Boolean.FALSE.equals(residentOpt.get().getActive())) {
            Map<String, Object> err = new HashMap<String, Object>();
            err.put("authorized", false);
            err.put("message", "Access denied: Your email is not added by the PG/Building Owner yet.");
            return ResponseEntity.status(403).body(err);
        }

        PgResidentAccess r = residentOpt.get();
        Map<String, Object> res = new HashMap<String, Object>();
        res.put("authorized", true);
        res.put("role", "CUSTOMER");
        res.put("name", r.getFullName() != null && !r.getFullName().isBlank() ? r.getFullName() : email);
        res.put("email", r.getEmail());
        res.put("phone", r.getPhone());
        res.put("roomNumber", r.getRoomNumber());
        res.put("bedCode", r.getBedCode());
        return ResponseEntity.ok(res);
    }

    @GetMapping("/residents")
    public List<PgResidentAccess> listResidents() {
        return residentRepository.findAllByOrderByIdDesc();
    }

    @PostMapping("/residents")
    public ResponseEntity<?> addResident(@RequestBody PgResidentAccess resident) {
        if (resident.getEmail() == null || resident.getEmail().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        String cleanEmail = resident.getEmail().trim().toLowerCase();
        Optional<PgResidentAccess> existing = residentRepository.findByEmailIgnoreCase(cleanEmail);
        if (existing.isPresent()) {
            PgResidentAccess ex = existing.get();
            if (resident.getFullName() != null) ex.setFullName(resident.getFullName());
            if (resident.getPhone() != null) ex.setPhone(resident.getPhone());
            if (resident.getRoomNumber() != null) ex.setRoomNumber(resident.getRoomNumber());
            if (resident.getBedCode() != null) ex.setBedCode(resident.getBedCode());
            ex.setActive(resident.getActive() != null ? resident.getActive() : true);
            return ResponseEntity.ok(residentRepository.save(ex));
        }
        resident.setEmail(cleanEmail);
        resident.setActive(resident.getActive() != null ? resident.getActive() : true);
        return ResponseEntity.ok(residentRepository.save(resident));
    }

    @DeleteMapping("/residents/{id}")
    public ResponseEntity<?> removeResident(@PathVariable Long id) {
        if (residentRepository.existsById(id)) {
            residentRepository.deleteById(id);
            return ResponseEntity.ok("Removed");
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/announcements")
    public List<PgAnnouncement> getAnnouncements() {
        return announcementRepository.findAllByOrderByIdDesc();
    }

    @PostMapping("/announcements")
    public PgAnnouncement createAnnouncement(@RequestBody PgAnnouncement notice) {
        return announcementRepository.save(notice);
    }

    @DeleteMapping("/announcements/{id}")
    public ResponseEntity<?> deleteAnnouncement(@PathVariable Long id) {
        if (announcementRepository.existsById(id)) {
            announcementRepository.deleteById(id);
            return ResponseEntity.ok("Deleted");
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/units")
    public List<PgUnitRecord> getUnits() {
        return unitRepository.findAllByOrderByIdAsc();
    }

    @PostMapping("/units")
    public PgUnitRecord addUnit(@RequestBody PgUnitRecord unit) {
        return unitRepository.save(unit);
    }

    @PutMapping("/units/{id}")
    public ResponseEntity<?> updateUnit(@PathVariable Long id, @RequestBody PgUnitRecord incoming) {
        return unitRepository.findById(id).map(existing -> {
            if (incoming.getBuildingName() != null) existing.setBuildingName(incoming.getBuildingName());
            if (incoming.getFloorName() != null) existing.setFloorName(incoming.getFloorName());
            if (incoming.getRoomNumber() != null) existing.setRoomNumber(incoming.getRoomNumber());
            if (incoming.getBedCode() != null) existing.setBedCode(incoming.getBedCode());
            if (incoming.getTenantName() != null) existing.setTenantName(incoming.getTenantName());
            if (incoming.getTenantEmail() != null) existing.setTenantEmail(incoming.getTenantEmail());
            if (incoming.getTenantPhone() != null) existing.setTenantPhone(incoming.getTenantPhone());
            if (incoming.getMonthlyRentInr() != null) existing.setMonthlyRentInr(incoming.getMonthlyRentInr());
            if (incoming.getMeterUnits() != null) existing.setMeterUnits(incoming.getMeterUnits());
            if (incoming.getUtilityShareInr() != null) existing.setUtilityShareInr(incoming.getUtilityShareInr());
            if (incoming.getRentStatus() != null) existing.setRentStatus(incoming.getRentStatus().toUpperCase());
            if (incoming.getOccupancyStatus() != null) existing.setOccupancyStatus(incoming.getOccupancyStatus().toUpperCase());
            if (incoming.getLeaveRequestNote() != null) existing.setLeaveRequestNote(incoming.getLeaveRequestNote());
            return ResponseEntity.ok(unitRepository.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/units/{id}")
    public ResponseEntity<?> deleteUnit(@PathVariable Long id) {
        if (unitRepository.existsById(id)) {
            unitRepository.deleteById(id);
            return ResponseEntity.ok("Deleted");
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/units/{id}/pay-rent")
    public ResponseEntity<?> payRent(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> payload) {
        return unitRepository.findById(id).map(unit -> {
            unit.setRentStatus("PAID");
            String payerName = (payload != null && payload.get("payerName") != null)
                    ? String.valueOf(payload.get("payerName"))
                    : (unit.getTenantName() != null ? unit.getTenantName() : "Resident");
            String payerEmail = (payload != null && payload.get("payerEmail") != null)
                    ? String.valueOf(payload.get("payerEmail"))
                    : (unit.getTenantEmail() != null ? unit.getTenantEmail() : "resident@pg.local");

            long totalPayable = Math.round((unit.getMonthlyRentInr() != null ? unit.getMonthlyRentInr() : 0.0)
                    + (unit.getUtilityShareInr() != null ? unit.getUtilityShareInr() : 0.0));

            PgTicketMessage receipt = new PgTicketMessage();
            receipt.setSenderRole("CUSTOMER");
            receipt.setSenderName(payerName);
            receipt.setSenderEmail(payerEmail);
            receipt.setRoomNumber(unit.getRoomNumber() + " (" + unit.getBedCode() + ")");
            receipt.setCategory("RENT_PAYMENT");
            receipt.setContent("Paid ₹" + totalPayable + " (Rent + Meter Share) via App");
            receipt.setStatus("RESOLVED");
            messageRepository.save(receipt);

            return ResponseEntity.ok(unitRepository.save(unit));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/units/{id}/leave-request")
    public ResponseEntity<?> requestLeave(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> payload) {
        return unitRepository.findById(id).map(unit -> {
            String reason = (payload != null && payload.get("reason") != null && !String.valueOf(payload.get("reason")).isBlank())
                    ? String.valueOf(payload.get("reason")).trim()
                    : "Requested room vacating / notice";
            unit.setOccupancyStatus("LEAVE_REQUESTED");
            unit.setLeaveRequestNote(reason);

            PgTicketMessage msg = new PgTicketMessage();
            msg.setSenderRole("CUSTOMER");
            msg.setSenderName(unit.getTenantName() != null && !unit.getTenantName().isBlank() ? unit.getTenantName() : "Resident");
            msg.setSenderEmail(unit.getTenantEmail() != null ? unit.getTenantEmail() : "resident@pg.local");
            msg.setRoomNumber(unit.getRoomNumber() + " (" + unit.getBedCode() + ")");
            msg.setCategory("LEAVE_REQUEST");
            msg.setContent("Room Leave Request: " + reason);
            msg.setStatus("OPEN");
            messageRepository.save(msg);

            return ResponseEntity.ok(unitRepository.save(unit));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/messages")
    public List<PgTicketMessage> getMessages() {
        return messageRepository.findAllByOrderByIdDesc();
    }

    @PostMapping("/messages")
    public PgTicketMessage createMessage(@RequestBody PgTicketMessage msg) {
        return messageRepository.save(msg);
    }

    @PatchMapping("/messages/{id}/resolve")
    public ResponseEntity<?> resolveMessage(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> payload) {
        return messageRepository.findById(id).map(msg -> {
            if (payload != null && payload.get("adminReply") != null) {
                msg.setAdminReply(String.valueOf(payload.get("adminReply")));
            }
            msg.setStatus("RESOLVED");
            return ResponseEntity.ok(messageRepository.save(msg));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/summary")
    public Map<String, Object> getSummary() {
        List<PgUnitRecord> units = unitRepository.findAll();
        long totalBeds = units.size();
        long occupiedBeds = units.stream().filter(u -> "OCCUPIED".equalsIgnoreCase(u.getOccupancyStatus()) || "LEAVE_REQUESTED".equalsIgnoreCase(u.getOccupancyStatus())).count();
        long vacantBeds = units.stream().filter(u -> "VACANT".equalsIgnoreCase(u.getOccupancyStatus())).count();
        long leaveRequests = units.stream().filter(u -> "LEAVE_REQUESTED".equalsIgnoreCase(u.getOccupancyStatus())).count();
        double collectedRent = units.stream().filter(u -> "PAID".equalsIgnoreCase(u.getRentStatus())).mapToDouble(u -> u.getMonthlyRentInr() != null ? u.getMonthlyRentInr() : 0.0).sum();
        double pendingRent = units.stream().filter(u -> !"PAID".equalsIgnoreCase(u.getRentStatus())).mapToDouble(u -> u.getMonthlyRentInr() != null ? u.getMonthlyRentInr() : 0.0).sum();
        double totalMeterUnits = units.stream().mapToDouble(u -> u.getMeterUnits() != null ? u.getMeterUnits() : 0.0).sum();
        long openTickets = messageRepository.findAll().stream().filter(m -> !"RESOLVED".equalsIgnoreCase(m.getStatus())).count();

        Map<String, Object> out = new HashMap<String, Object>();
        out.put("totalBeds", totalBeds);
        out.put("occupiedBeds", occupiedBeds);
        out.put("vacantBeds", vacantBeds);
        out.put("leaveRequests", leaveRequests);
        out.put("collectedRentInr", Math.round(collectedRent));
        out.put("pendingRentInr", Math.round(pendingRent));
        out.put("totalMeterUnits", Math.round(totalMeterUnits));
        out.put("openTickets", openTickets);
        return out;
    }
}
