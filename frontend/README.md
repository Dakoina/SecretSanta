# Secret Santa in Angular

Zie de [projecthandleiding](../README.md) voor de lokale server, toegang en tests. De normale build neemt de Angular-uitvoer op in Quarkus.

Met Node 24 kun je in deze map ook `npm start` gebruiken naast de lokale demo. De Angular-server stuurt verzoeken onder `/api` door naar `http://127.0.0.1:8381`. Om een voorbeeldmail op de ontwikkelserver te testen, vervang je in die link alleen het deel vóór `/#lootje=` door de URL van de Angular-server.

Gebruik `npm test -- --watch=false` voor de frontendtests en `npm run build` voor de productieversie.
