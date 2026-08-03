# CustomJoin

Личное сообщение и личный звук при входе на сервер. Написан под **Folia 26.1.2**
(работает и на Paper той же версии), Java 25.

## Установка

1. Положить `CustomJoin-1.0.0.jar` в папку `plugins/`.
2. Перезапустить сервер — рядом появятся `plugins/CustomJoin/config.yml` и `players.yml`.
3. При необходимости поправить `config.yml` и выполнить `/joinmsg reload`.

## Команды

### `/joinmessage` · алиасы `/joinmsg`, `/jm`

| Команда | Что делает |
| --- | --- |
| `/joinmsg` | карточка: текущее сообщение, лимит, доступность цветов |
| `/joinmsg set <текст>` | установить своё сообщение |
| `/joinmsg preview` | посмотреть, как его увидят другие |
| `/joinmsg colors` | список доступных цветов и градиентов |
| `/joinmsg off` | вернуть обычное сообщение |
| `/joinmsg reload` | перечитать конфиг · `customjoin.admin` |
| `/joinmsg clear <ник>` | стереть данные игрока · `customjoin.admin` |

### `/joinsound` · алиас `/js`

| Команда | Что делает |
| --- | --- |
| `/joinsound` | карточка: текущий звук |
| `/joinsound list [стр.]` | каталог из 30 звуков с кнопками `[▶]` прослушать и `[✔]` выбрать |
| `/joinsound set <id>` | выбрать звук |
| `/joinsound preview <id>` | прослушать |
| `/joinsound random` | случайный звук |
| `/joinsound off` | убрать звук входа |
| `/joinsound reload` | перечитать конфиг · `customjoin.admin` |

## Права

| Право | По умолчанию | Что даёт |
| --- | --- | --- |
| `customjoin.message` | все | доступ к `/joinmessage` |
| `customjoin.sound` | все | доступ к `/joinsound` |
| `customjoin.color` | оператор | цвета и градиенты в сообщении |
| `customjoin.length.extended` | оператор | увеличенный лимит символов |
| `customjoin.admin` | оператор | `reload` и `clear <ник>` |
| `customjoin.*` | оператор | всё сразу |

## Настройка

Всё в одном файле `config.yml`:

- `join-message.max-length` — лимит символов (по умолчанию 24), `extended-length` — для права
  `customjoin.length.extended`;
- `join-message.format` — обёртка сообщения, плейсхолдеры `<player>` и `<message>`;
- `join-sound.audience` — `EVERYONE`, `SELF` или `RADIUS` (с `radius`);
- `sounds` — каталог: `id`, `name`, `key`, `volume`, `pitch`. Можно добавлять свои;
- `lang` — все тексты плагина.

Форматирование — [MiniMessage](https://docs.advntr.dev/minimessage/format).

## Как это устроено

**Безопасность ввода.** Сообщение игрока видят все, поэтому оно разбирается по белому
списку тегов: только цвета, градиенты и начертание. Теги `click`, `hover`, `insertion`,
`translate`, `selector`, `score`, `nbt` не работают ни у кого, включая администраторов, —
они останутся обычным текстом. Символ `§` вырезается, переводы строк схлопываются.
Лимит считается по видимым символам, так что цветовые теги его не съедают.

**Folia.** Плагин нигде не трогает `Bukkit.getScheduler()`. Сообщение о входе ставится
через `PlayerJoinEvent#joinMessage`, рассылку делает сам сервер. Звук каждому слушателю
ставится через его собственный `EntityScheduler`, позиция для режима `RADIUS` читается в
потоке самого слушателя. Файл `players.yml` пишется вне игровых потоков и только при
изменениях; вход игрока не обращается к диску.

## Сборка

Нужна **JDK 25** — это требование Minecraft 26.1.

```bash
mvn package
```

Готовый `target/CustomJoin-1.0.0.jar` не содержит зависимостей: Adventure и MiniMessage
уже есть в сервере.
