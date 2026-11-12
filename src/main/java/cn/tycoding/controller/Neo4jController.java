package cn.tycoding.controller;

import cn.tycoding.entity.Person;
import cn.tycoding.mapper.PersonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/neo4j")
public class Neo4jController {

    @Autowired
    private PersonRepository personRepository;

    @PostMapping("/test")
    public String testNeo4j() {
        // 创建一个Person节点
        Person person = new Person();
        person.setName("John");
        person.setAge(30);

        // 保存到Neo4j
        personRepository.save(person);

        // 查找并返回
        Person foundPerson = personRepository.findByName("John");
        return "Neo4j测试成功！找到用户：" + foundPerson.getName();
    }

    @PostMapping("/create")
    public String createRelationship() {
        // 创建两个Person节点
        Person alice = new Person("Alice", 25);
        Person bob = new Person("Bob", 28);

        // 建立朋友关系
        alice.addFriend(bob);

        // 保存到Neo4j
        personRepository.save(alice);

        return "成功创建节点和关系！Alice和Bob成为朋友。";
    }

    @GetMapping("/findAll")
    public Iterable<Person> findAll() {
        // 查询所有Person节点
        return personRepository.findAll();
    }
}
