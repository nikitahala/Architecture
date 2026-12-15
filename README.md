# Architecture

Практическое занятие № 1 • Тарасов Никита Алексеевич, ЭПБО-01-25

## Сборка и запуск

Из корня репозитория в терминале с JDK 21 выполните

```sh
javac -d out KR1/Main.java KR1/Hello.java KR1/HelloMessage.java
java -cp out Main
```

Ожидаемый результат — одна строка `Hello, World!` с переводом строки.
Main вызывает Hello.printHelloWorld(System.out). Класс HelloMessage возвращает текст.
Для проверки истории веток выполните `git log --graph --oneline --all`.

[Отчёт по практическому занятию № 1 (PDF)](Git-Java.pdf)
