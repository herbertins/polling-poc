Dado o seguinte problema, atue como arquiteto de software e me explique como funcionam cada uma das 3 tecnologias apresentada, de forma que eu consiga levar para aprovação da diretoria em utilizar uma das 3 tecnologias.

Ao listar os contratos de um cliente disponíveis para renegociação, precisamos chamar o sistema produto de cada contrato para que seja apresentado no frontend o valor atualizado do contrato, porque isso é necessário? Porque os dados da primeira listagem, são dados adormecido com pelo menos um dia de defasagem e o cliente deseja ver o valor correto do contrato. 

Problema: Tem clientes que possuem mais de 1000 contratos e listar todos esses contratos e atualizar o saldo de cada um deles torna-se inviável dado que nosso tempo de resposta da api para o backend tem que ser de até 8 segundos. 

Soluções: Utilização de uma paginação na api de lista contratos e a possivel utilização de uma das tecnologias WebSocket, WebHook ou Polling.

Observações:
 - Não devemos ter alteração no sistema produto, hoje chamamos via integração de um serviço externo.
 - Devemos alterar apenas o backend e frontend
 - me de exemplos intuitivos para entender como cada um deles funcionam. 
 - Se possível consulte onde já é usado cada uma das tecnologias.