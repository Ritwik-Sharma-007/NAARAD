const axios = require('axios');

const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:8080';

function client(token, jurisdictionId) {
  return axios.create({
    baseURL: BACKEND_URL,
    headers: {
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(jurisdictionId ? { 'X-Jurisdiction-Id': jurisdictionId } : {}),
    },
    validateStatus: () => true, // let callers handle non-2xx explicitly
  });
}

module.exports = { client, BACKEND_URL };
