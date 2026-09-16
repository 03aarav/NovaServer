import http from 'k6/http';
import { check } from 'k6';

export const options = {
    vus: 100,
    duration: '30s',
};

export default function () {

    const response =
        http.get('http://localhost:8080/health');

    const success = check(response, {
        'status is 200': (r) => r.status === 200,
        'body is correct': (r) => r.body === 'Server is Healthy',
    });

    if (!success) {
        console.log(
            `FAILED: status=${response.status}, ` +
            `body="${response.body}", ` +
            `error=${response.error}`
        );
    }
}