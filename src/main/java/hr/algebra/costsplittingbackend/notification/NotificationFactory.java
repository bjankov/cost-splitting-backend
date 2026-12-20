package hr.algebra.costsplittingbackend.notification;

/*
 * ======================================================================================
 * OBRAZAC: Abstract Factory (Creational)  -  apstraktna tvornica [Developer 4 - Obavijesti]
 * ======================================================================================
 *
 * PROBLEM
 *   Svaki kanal obavijesti traži PAR međusobno povezanih objekata: način FORMATIRANJA poruke
 *   i način ISPORUKE. Email traži pristojan tekst s pozdravom, a in-app kratku rečenicu koja
 *   se sprema u bazu. Kad bi se formatter i sender birali odvojeno, lako bi se pomiješali
 *   (npr. in-app formatter + email sender).
 *
 * ZAŠTO BAŠ ABSTRACT FACTORY
 *   Abstract Factory stvara OBITELJI srodnih objekata bez da klijent zna konkretne klase.
 *   Konkretna tvornica (po kanalu) garantira da formatter i sender uvijek pripadaju istom
 *   kanalu. Dispatcher radi samo s apstrakcijama: tvornica -> formatter + sender.
 *   Novi kanal (npr. SMS) = nova tvornica s dva proizvoda; Dispatcher se ne mijenja.
 *
 * KAKO RADI
 *   Spring ubrizga sve NotificationFactory beanove u NotificationDispatcher. Za svaki
 *   uključen kanal Dispatcher:
 *        factory.createFormatter().format(event, recipient)  ->  poruka
 *        factory.createSender().send(recipient, poruka)
 *
 * ULOGE:  AbstractFactory = ovo sučelje
 *         ConcreteFactory = InAppNotificationFactory, EmailNotificationFactory
 *         AbstractProduct = MessageFormatter, NotificationSender
 *         ConcreteProduct = unutarnje klase unutar konkretnih tvornica
 */
public interface NotificationFactory {

    ChannelType channel();

    MessageFormatter createFormatter();

    NotificationSender createSender();
}
