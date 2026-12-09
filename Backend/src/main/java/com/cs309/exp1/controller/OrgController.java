package com.cs309.exp1.controller;

import com.cs309.exp1.model.Event;
import com.cs309.exp1.model.Org;
import com.cs309.exp1.model.OrgMember;
import com.cs309.exp1.model.User;
import com.cs309.exp1.repository.EventRepository;
import com.cs309.exp1.repository.OrgRepository;
import com.cs309.exp1.repository.OrgMemberRepository;
import com.cs309.exp1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/orgs")
public class OrgController {

    @Autowired
    private  OrgRepository orgRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private OrgMemberRepository orgMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public List<Org> getAllOrgs(){
        return orgRepository.findAll();

    }

    @GetMapping("/{id}")
    public ResponseEntity<Org> getOrgById(@PathVariable Long id){
        return orgRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    @PostMapping
    public ResponseEntity<Org> createOrg(@RequestBody Org org) {
        org.setId(null);
        Org saved = orgRepository.save(org);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
    @PutMapping("/{id}")
    public ResponseEntity<Org> updateOrg(@PathVariable Long id, @RequestBody Org updateOrg) {
        return orgRepository.findById(id).map(o -> {
            o.setName(updateOrg.getName());
            o.setDescription(updateOrg.getDescription());
            return ResponseEntity.ok(orgRepository.save(o));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrg(@PathVariable Long id) {
        if (!orgRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        orgRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/events")
    public ResponseEntity<List<Event>> getOrgEvents(@PathVariable Long id){
        if(!orgRepository.existsById(id)){
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(eventRepository.findByOrgIdOrderByStartTimeAsc(id));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<?> getMembers(@PathVariable Long id){
        if (!orgRepository.existsById(id)){
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error","Organization not found"));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (OrgMember m : orgMemberRepository.findByOrgIdOrderByJoinedAtAsc(id)){
            result.add(memberJson(m));
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<?> joinOrg(@PathVariable Long id,@RequestBody Map<String,Object> body){
       Org org = orgRepository.findById(id).orElse(null);
    if (org == null){
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Organization not found"));
    }
    if (body.get("userId") == null){
        return ResponseEntity.badRequest().body(Map.of("error","userId is required"));
    }
        Long userId;
        try {
            userId = Long.valueOf(body.get("userId").toString().trim());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of("error","userId must be a number"));
        }
    User user = userRepository.findById(userId).orElse(null);
    if (user == null){
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not Found"));
    }
    if (orgMemberRepository.findByOrgIdAndUserId(id, userId).isPresent()){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error","Already a Member"));
    }
    String role;
        if (orgMemberRepository.existsByOrgIdAndRole(id, "OWNER")) role = "MEMBER";
        else role = "OWNER";
        OrgMember saved = orgMemberRepository.save(new OrgMember(org,user,role));
    return ResponseEntity.status(HttpStatus.CREATED).body(memberJson(saved));
}

    @PutMapping("/{id}/members/{targetId}")
    public ResponseEntity<?> changeRole(@PathVariable Long id, @PathVariable Long targetId ,@RequestParam Long actorId ,@RequestBody Map<String,Object>body){

        OrgMember actor = orgMemberRepository.findByOrgIdAndUserId(id, actorId).orElse(null);
        if (actor == null || !"OWNER".equals(actor.getRole())){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Only the owner can change roles"));
        }
        OrgMember target = orgMemberRepository.findByOrgIdAndUserId(id, targetId).orElse(null);
        if (target == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Member not found"));
        }
        if ("OWNER".equals(target.getRole())) {
            return ResponseEntity.badRequest().body(Map.of("error", "The owner's role can't be changed"));
        }
        String newRole = body.get("role") == null ? "" : body.get("role").toString().trim().toUpperCase();
        if (!newRole.equals("ADMIN") && !newRole.equals("MEMBER")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Role must be ADMIN or MEMBER"));
        }
        target.setRole(newRole);
        return ResponseEntity.ok(memberJson(orgMemberRepository.save(target)));
        }
    @DeleteMapping("/{id}/members/{targetId}")
    public ResponseEntity<?> removeMember(@PathVariable Long id, @PathVariable Long targetId, @RequestParam Long actorId) {

        OrgMember target = orgMemberRepository.findByOrgIdAndUserId(id, targetId).orElse(null);
        if (target == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Member not found"));
        }
        boolean leaving = actorId.equals(targetId);
        if (leaving) {
            if ("OWNER".equals(target.getRole())) {
                return ResponseEntity.badRequest().body(Map.of("error", "The owner can't leave the organization"));
            }
        } else {
            OrgMember actor = orgMemberRepository.findByOrgIdAndUserId(id, actorId).orElse(null);
            String actorRole = actor == null ? "" : actor.getRole();
            boolean allowed = ("OWNER".equals(actorRole) || "ADMIN".equals(actorRole))
                    && "MEMBER".equals(target.getRole());
            if (!allowed) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "You don't have permission to remove this member"));
            }
        }
        orgMemberRepository.delete(target);
        return ResponseEntity.ok(Map.of("message", leaving ? "Left organization" : "Member removed"));


    }
    private Map<String, Object> memberJson(OrgMember m) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", m.getId());
        row.put("userId", m.getUser().getId());
        row.put("userName", m.getUser().getName());
        row.put("role", m.getRole());
        row.put("joinedAt", m.getJoinedAt().toString());
        return row;
    }
}

