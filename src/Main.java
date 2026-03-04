import java.util.*;

// 1. IMediator
interface IMediator {
    void addUser(IUser user);
    void removeUser(IUser user);

    void createChannel(String channelName);
    void joinChannel(String channelName, IUser user);
    void leaveChannel(String channelName, IUser user);

    void sendMessage(String channelName, String message, IUser sender);
    void sendPrivateMessage(String message, IUser sender, String receiverName);
    void sendCrossChannelMessage(String fromChannel, String toChannel, String message, IUser sender);

    void blockUser(String channelName, String userName);
}

// 2. IUser
interface IUser {
    String getName();
    void receive(String message);

    void send(String channel, String message);
    void sendPrivate(String message, String receiverName);
    void sendCross(String fromChannel, String toChannel, String message);
}

// 3. User
class User implements IUser {

    private String name;
    private IMediator mediator;

    public User(String name, IMediator mediator) {
        this.name = name;
        this.mediator = mediator;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void send(String channel, String message) {
        mediator.sendMessage(channel, message, this);
    }

    @Override
    public void sendPrivate(String message, String receiverName) {
        mediator.sendPrivateMessage(message, this, receiverName);
    }

    @Override
    public void sendCross(String fromChannel, String toChannel, String message) {
        mediator.sendCrossChannelMessage(fromChannel, toChannel, message, this);
    }

    @Override
    public void receive(String message) {
        System.out.println("[" + name + " получил]: " + message);
    }
}

// 4. ChannelMediator
class ChannelMediator implements IMediator {

    private Map<String, List<IUser>> channels = new HashMap<>();
    private Map<String, IUser> users = new HashMap<>();
    private Map<String, Set<String>> blockedUsers = new HashMap<>();

    @Override
    public void addUser(IUser user) {
        users.put(user.getName(), user);
    }

    @Override
    public void removeUser(IUser user) {
        users.remove(user.getName());
    }

    @Override
    public void createChannel(String channelName) {
        channels.putIfAbsent(channelName, new ArrayList<>());
        blockedUsers.putIfAbsent(channelName, new HashSet<>());
        System.out.println("Канал создан: " + channelName);
    }

    @Override
    public void joinChannel(String channelName, IUser user) {

        if (!channels.containsKey(channelName)) {
            createChannel(channelName);
        }

        channels.get(channelName).add(user);
        notifyChannel(channelName, user.getName() + " вошел в канал");
    }

    @Override
    public void leaveChannel(String channelName, IUser user) {

        if (!channels.containsKey(channelName)) {
            System.out.println("Ошибка: Канал не существует.");
            return;
        }

        channels.get(channelName).remove(user);
        notifyChannel(channelName, user.getName() + " вышел из канала");
    }

    @Override
    public void sendMessage(String channelName, String message, IUser sender) {

        if (!channels.containsKey(channelName)) {
            System.out.println("Ошибка: Канал не существует.");
            return;
        }

        if (!channels.get(channelName).contains(sender)) {
            System.out.println("Ошибка: Пользователь не состоит в канале.");
            return;
        }

        if (blockedUsers.get(channelName).contains(sender.getName())) {
            System.out.println("Пользователь " + sender.getName() + " заблокирован в канале.");
            return;
        }

        for (IUser user : channels.get(channelName)) {
            if (!user.getName().equals(sender.getName())) {
                user.receive("[" + channelName + "] "
                        + sender.getName() + ": " + message);
            }
        }
    }

    @Override
    public void sendPrivateMessage(String message, IUser sender, String receiverName) {

        IUser receiver = users.get(receiverName);

        if (receiver == null) {
            System.out.println("Ошибка: Пользователь не найден.");
            return;
        }

        receiver.receive("[PRIVATE] " + sender.getName() + ": " + message);
    }

    @Override
    public void sendCrossChannelMessage(String fromChannel, String toChannel, String message, IUser sender) {

        if (!channels.containsKey(toChannel)) {
            System.out.println("Ошибка: Канал назначения не существует.");
            return;
        }

        for (IUser user : channels.get(toChannel)) {
            user.receive("[Cross from " + fromChannel + "] "
                    + sender.getName() + ": " + message);
        }
    }

    @Override
    public void blockUser(String channelName, String userName) {

        if (!channels.containsKey(channelName)) {
            System.out.println("Ошибка: Канал не существует.");
            return;
        }

        blockedUsers.get(channelName).add(userName);
        System.out.println("Пользователь " + userName +
                " заблокирован в канале " + channelName);
    }

    private void notifyChannel(String channelName, String message) {

        for (IUser user : channels.get(channelName)) {
            user.receive("[SYSTEM " + channelName + "] " + message);
        }
    }
}

// 5. CLIENT CODE
public class MediatorChatDemo {

    public static void main(String[] args) {

        IMediator mediator = new ChannelMediator();

        IUser alice = new User("Alice", mediator);
        IUser bob = new User("Bob", mediator);
        IUser charlie = new User("Charlie", mediator);

        mediator.addUser(alice);
        mediator.addUser(bob);
        mediator.addUser(charlie);

        mediator.createChannel("Java");
        mediator.createChannel("Gaming");

        mediator.joinChannel("Java", alice);
        mediator.joinChannel("Java", bob);
        mediator.joinChannel("Gaming", charlie);

        alice.send("Java", "Привет всем!");
        bob.send("Java", "Привет Alice!");

        // Приватное сообщение
        alice.sendPrivate("Это приватное сообщение", "Bob");

        // Кросс-канал
        alice.sendCross("Java", "Gaming", "Привет Gaming!");

        // Блокировка
        mediator.blockUser("Java", "Bob");
        bob.send("Java", "Меня слышно?");

        // Ошибка
        charlie.send("Java", "Я не в этом канале");
    }
}
