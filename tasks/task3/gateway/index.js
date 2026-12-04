import { ApolloServer } from '@apollo/server';
import { startStandaloneServer } from '@apollo/server/standalone';
import { ApolloGateway, IntrospectAndCompose, RemoteGraphQLDataSource } from '@apollo/gateway';

class AuthenticatedDataSource extends RemoteGraphQLDataSource {
    willSendRequest({ request, context }) {
        if (context?.req?.headers?.['userid']) {
            request.http.headers.set('userid', context.req.headers['userid']);
        }
    }
}

const gateway = new ApolloGateway({
    supergraphSdl: new IntrospectAndCompose({
        subgraphs: [
            { name: 'booking', url: 'http://booking-subgraph:4001/graphql' },
            { name: 'hotel', url: 'http://hotel-subgraph:4002/graphql' },
            { name: 'promocode', url: 'http://promocode-subgraph:4003/graphql' },
        ],
    }),
    buildService({ url }) {
        return new AuthenticatedDataSource({ url });
    },
});

const server = new ApolloServer({ gateway });

startStandaloneServer(server, {
    listen: { port: 4000 },
    context: async ({ req }) => ({ req }),
}).then(({ url }) => {
    console.log(`🚀 Gateway ready at ${url}`);
});
