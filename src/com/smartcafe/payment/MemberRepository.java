package com.smartcafe.payment;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** 전화번호(회원 ID)로 회원을 조회하는 저장소. */
public class MemberRepository {
    private final Map<String, Member> members = new LinkedHashMap<>();

    public static MemberRepository createDefault() {
        MemberRepository repo = new MemberRepository();
        repo.register(new Member("010-1234-5678", "김민수", 20000));
        repo.register(new Member("010-9876-5432", "이지은", 3000));
        return repo;
    }

    public static String normalize(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }

    public void register(Member member) {
        members.put(normalize(member.getPhone()), member);
    }

    public void clear() { members.clear(); }

    public Optional<Member> findByPhone(String phone) {
        return Optional.ofNullable(members.get(normalize(phone)));
    }

    public Collection<Member> findAll() {
        return Collections.unmodifiableCollection(members.values());
    }
}
