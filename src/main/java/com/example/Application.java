package com.example;
import org.springframework.boot.*;import org.springframework.boot.autoconfigure.*;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;import org.springframework.jdbc.core.JdbcTemplate;
@SpringBootApplication @Controller public class Application {
 private final JdbcTemplate db; public Application(JdbcTemplate db){this.db=db;}
 public static void main(String[] args){SpringApplication.run(Application.class,args);}
 @GetMapping("/health") @ResponseBody public String health(){return "ok";}
 private void init(){db.execute("CREATE TABLE IF NOT EXISTS employees(id INT AUTO_INCREMENT PRIMARY KEY,name VARCHAR(100) NOT NULL,department VARCHAR(100) NOT NULL)");}
 @GetMapping("/") public String index(Model m){init();m.addAttribute("rows",db.queryForList("SELECT * FROM employees ORDER BY id DESC"));return "index";}
 @PostMapping("/") public String add(@RequestParam String name,@RequestParam String department){init();db.update("INSERT INTO employees(name,department) VALUES (?,?)",name,department);return "redirect:/";}
}
