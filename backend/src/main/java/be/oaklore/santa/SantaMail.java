package be.oaklore.santa;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

record SantaMail(String subject, String text, String html) {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy 'om' HH:mm", Locale.forLanguageTag("nl-BE"))
        .withZone(ZoneId.of("Europe/Brussels"));

    static SantaMail test(String origin) {
        String subject = "Testmail van Secret Santa";
        String headline = "De kerstpost komt aan!";
        String intro = "Ho ho ho!";
        String message = "Deze testmail heeft de weg van de Noordpool naar je inbox gevonden. De mailinstellingen werken.";
        String note = "Dit is alleen een test. De trekking blijft ongewijzigd en alleen jij kreeg dit bericht.";
        return card(subject, "Testmail", intro, headline, message, note, "Naar Secret Santa", origin + "/",
            "Fijne feestdagen!");
    }

    static SantaMail invitation(ProjectStore.Project project, int index, String link) {
        var giver = project.members().get(index);
        var recipient = project.members().get(giver.recipient());
        var amount = project.budget().stripTrailingZeros();
        String price = amount.setScale(amount.scale() > 0 ? 2 : 0).toPlainString().replace('.', ',');
        String validity = project.exchangeDate() == null
            ? "Je persoonlijke link werkt tot " + DATE.format(Instant.ofEpochMilli(giver.expires())) + " (Belgische tijd)."
            : "We wisselen de cadeaus uit op " + GiftDate.display(project.exchangeDate())
                + ". Je persoonlijke link werkt die dag nog tot en met 23.59 uur (Belgische tijd).";
        return card("Je lootje voor " + project.title(), project.title(), "Dag " + giver.name() + ",",
            "Jij bent de Secret Santa van " + recipient.name() + "!",
            "We mikken op ongeveer € " + price + ". Een ludiek cadeau is altijd welkom!",
            validity + " Stuur je link niet door. "
                + "Is het lijstje nog leeg? Kijk dan later nog eens via dezelfde link.",
            "Bekijk en deel je wensen", link, "Veel plezier met zoeken!");
    }

    static SantaMail wishesChanged(ProjectStore.Project project, int index) {
        var giver = project.members().get(index);
        var owner = project.members().get(giver.recipient());
        return card("Een nieuw bericht voor je lootje", project.title(), "Dag " + giver.name() + ",",
            owner.name() + " heeft het verlanglijstje bijgewerkt!",
            "Open de persoonlijke link uit je uitnodiging om het lijstje te bekijken.",
            "Heb je je lootje al open? Klik dan op ‘Vernieuwen’.", null, null, "Veel plezier met zoeken!");
    }

    private static SantaMail card(String subject, String title, String greeting, String headline, String message,
                                  String note, String action, String url, String goodbye) {
        String button = url == null ? "" : """
                      <table role="presentation" cellspacing="0" cellpadding="0">
                        <tr><td bgcolor="#12483c" align="center" style="border-radius:28px;mso-padding-alt:14px 22px">
                          <a href="%s" style="display:inline-block;padding:14px 22px;font:bold 16px/1.3 Arial,sans-serif;color:#ffffff;text-decoration:none">%s</a>
                        </td></tr>
                      </table>
            """.formatted(escape(url), escape(action));
        String plain = """
            %s

            %s
            %s

            %s%s

            %s
            De kerstman
            """.formatted(greeting, headline, message, url == null ? "" : action + "\n" + url + "\n\n", note, goodbye);
        String html = """
            <!doctype html>
            <html lang="nl-BE">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <meta name="referrer" content="no-referrer">
              <title>Secret Santa</title>
            </head>
            <body style="margin:0;background:#f4efe4;color:#284b41;font:16px/1.6 Arial,sans-serif">
              <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" bgcolor="#f4efe4">
                <tr><td align="center" style="padding:24px 10px">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" bgcolor="#fffdf7"
                    style="max-width:540px;border-radius:20px;overflow:hidden;border:1px solid #e6decb">
                    <tr><td align="center" bgcolor="#103f36" style="padding:22px 12px;color:#fffbeb;border-radius:19px 19px 0 0">
                      <div aria-hidden="true" style="color:#ffdc91;letter-spacing:6px;font-size:16px">✦ &nbsp; ❄ &nbsp; ✦</div>
                      <div style="font:bold 36px/1.3 Georgia,serif">Secret <i style="color:#ffb6a2">Santa</i></div>
                      <div style="margin-top:8px;color:#ffdf9a;font:bold 13px/1.5 Arial,sans-serif;letter-spacing:2px;text-transform:uppercase;overflow-wrap:anywhere">%s</div>
                    </td></tr>
                    <tr><td align="center" style="padding:26px 24px 16px;word-break:normal;overflow-wrap:anywhere">
                      <div aria-hidden="true" style="font-size:38px;line-height:1.3">🎁</div>
                      <p style="font:17px/1.5 Arial,sans-serif;margin:12px 0 2px;color:#284b41">%s</p>
                      <h1 style="font:bold 29px/1.2 Georgia,serif;color:#b02d28;margin:0 0 16px">%s</h1>
                      <p style="font:16px/1.55 Arial,sans-serif;color:#284b41;max-width:370px;margin:0 auto 22px">%s</p>
                      %s
                      <p style="font:14px/1.5 Arial,sans-serif;color:#47675d;max-width:390px;margin:18px auto 6px">%s</p>
                    </td></tr>
                    <tr><td align="center" style="border-top:1px dashed #d9cdb6;padding:20px 14px 24px">
                      <div style="font:15px/1.5 Arial,sans-serif;color:#284b41">%s</div>
                      <div style="font:italic bold 23px/1.5 Georgia,serif;color:#a52d27">De kerstman</div>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(escape(title), escape(greeting), escape(headline), escape(message), button,
                escape(note), escape(goodbye));
        return new SantaMail(subject, plain, html);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
